package dev.meak.server;


import lombok.RequiredArgsConstructor;
import dev.meak.auth.*;
import dev.meak.auth.idp.ExternalIDPServices;
import dev.meak.auth.idp.ExternalIDPTokens;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;

@Component
@RequiredArgsConstructor
public class UserSecurityServiceImpl implements UserSecurityService {

    private final TokenService tokenService;
    private final LocalTokenService localTokenService;
    private final ExternalIDPServices externalIDPServices;
    private final AccessTokenCache accessTokenCache;

    @Override
    public void update(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        securityAttributes.setUserId(null);
        securityAttributes.setRoles(new HashSet<>());
        boolean canRenew = tokenStatus.getRenewToken() != null && !tokenStatus.getRenewToken().isBlank();
        if (tokenStatus.getAccessToken() == null || tokenStatus.getAccessToken().isEmpty()) {
            // Browsers discard expired cookies before the next page, action or SSE request.
            if (canRenew) {
                try {
                    renewLocalTokens(tokenStatus, securityAttributes);
                } catch (AuthenticationException ignored) {
                    // Without a verified local session there is no issuer for external renewal.
                }
            }
            return;
        }
        try {
            updateUserContextWithValidAccessToken(tokenStatus, securityAttributes);
        } catch (TokenExpiredException expired) {
            if (canRenew) {
                try {
                    renewTokensAndUpdateContext(tokenStatus, securityAttributes);
                } catch (AuthenticationException ignored) {
                    // The page guard handles an expired session like any other anonymous request.
                }
            }
        } catch (InvalidTokenException ignored) {
            // An invalid access token is not an invitation to renew.
        }
    }

    private void updateUserContextWithValidAccessToken(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        AccessTokenClaims claims = accessTokenCache.getClaims(tokenStatus.getAccessToken(), this::decodeAccessToken);
        if (claims.getExpiresAtSeconds() <= Instant.now().getEpochSecond()) throw new TokenExpiredException();
        if (tokenStatus.getUse() == TokenStatus.Use.EVENT_STREAM) {
            tokenStatus.setSessionExpiresAt(Instant.ofEpochSecond(claims.getExpiresAtSeconds()));
            if (tokenStatus.getRenewToken() != null && !tokenStatus.getRenewToken().isBlank()) {
                try {
                    var refresh = localTokenService.decodeRenewToken(tokenStatus.getRenewToken());
                    if (refresh.isLocalRefresh() && claims.getUserId().equals(refresh.getUserId())
                            && refresh.getExpiresAtSeconds() > claims.getExpiresAtSeconds()) {
                        tokenStatus.setSessionExpiresAt(Instant.ofEpochSecond(refresh.getExpiresAtSeconds()));
                    }
                } catch (AuthenticationException ignored) {
                    // A valid access token alone only authorizes the stream up to its own expiry.
                }
            }
        }
        securityAttributes.setUserId(claims.getUserId());
        securityAttributes.setRoles(new HashSet<>(claims.getRoles()));
    }

    private void renewTokensAndUpdateContext(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        try {
            renewLocalTokens(tokenStatus, securityAttributes);
            return;
        } catch (InvalidTokenException ignored) {
            // The refresh token is not signed by the local key; renew through the configured external issuer.
        }
        if (tokenStatus.getUse() != TokenStatus.Use.ACTION) return;
        String issuer = tokenService.extractIssuer(tokenStatus.getAccessToken());
        renewExternalTokens(tokenStatus, securityAttributes, issuer);
    }

    private void renewLocalTokens(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        var account = localTokenService.resolveSessionAccount(tokenStatus.getRenewToken());
        if (tokenStatus.getAccessToken() != null && !tokenStatus.getAccessToken().isEmpty()
                && !account.getUserId().equals(tokenService.extractUserId(tokenStatus.getAccessToken()))) {
            throw new AuthenticationException("Session account changed");
        }
        if (tokenStatus.getUse() == TokenStatus.Use.ACTION) {
            var tokens = localTokenService.newTokens(account);
            tokenStatus.setAccessToken(tokens.getAccessToken());
            tokenStatus.setRenewToken(tokens.getRenewToken());
            tokenStatus.setExpiresIn(tokens.getAccessTokenExpiresIn());
            tokenStatus.setRenewExpiresIn(tokens.getRenewTokenExpiresIn());
        } else if (tokenStatus.getUse() == TokenStatus.Use.EVENT_STREAM) {
            var refresh = localTokenService.decodeRenewToken(tokenStatus.getRenewToken());
            tokenStatus.setSessionExpiresAt(Instant.ofEpochSecond(refresh.getExpiresAtSeconds()));
        }
        securityAttributes.setUserId(account.getUserId());
        securityAttributes.setRoles(new HashSet<>(account.getRoles()));
    }

    private void renewExternalTokens(TokenStatus tokenStatus, SecurityAttributes securityAttributes, String issuer) {
        var externalIdpService = externalIDPServices.getServiceForIssuer(issuer);
        if (externalIdpService == null) {
            throw new InvalidTokenException("No external IDP service found for issuer: " + issuer);
        }
        ExternalIDPTokens tokens;
        try {
            tokens = externalIdpService.fetchRenewedTokens(tokenStatus.getRenewToken());
        } catch (Exception e) {
            throw new AuthenticationException(e);
        }
        var renewTokenClaims = decodeRenewToken(tokens.getRefreshToken());
        var accessTokenClaims = decodeAccessToken(tokens.getAccessToken());
        tokenStatus.setAccessToken(tokens.getAccessToken());
        tokenStatus.setRenewToken(tokens.getRefreshToken());
        tokenStatus.setExpiresIn(Duration.between(Instant.now(), Instant.ofEpochSecond(accessTokenClaims.getExpiresAtSeconds())));
        tokenStatus.setRenewExpiresIn(Duration.between(Instant.now(), Instant.ofEpochSecond(renewTokenClaims.getExpiresAtSeconds())));
        securityAttributes.setUserId(renewTokenClaims.getUserId());
        securityAttributes.setRoles(new HashSet<>(accessTokenClaims.getRoles()));
    }

    private AccessTokenClaims decodeAccessToken(String token) {
        try {
            return localTokenService.decodeAccessToken(token);
        } catch (InvalidTokenException ignored) {
            // Token is not signed by the local key; try configured external IDPs below.
        }
        var issuer = tokenService.extractIssuer(token);
        var externalIdpService = externalIDPServices.getServiceForIssuer(issuer);
        if (externalIdpService == null) {
            throw new InvalidTokenException("No external IDP service found for issuer: " + issuer);
        }
        var keyId = tokenService.extractKeyId(token);
        var publicKey = externalIdpService.getJsonWebKey(keyId);
        return tokenService.decodeAccessToken(token, publicKey);
    }


    private RenewTokenClaims decodeRenewToken(String token) {
        try {
            return localTokenService.decodeRenewToken(token);
        } catch (InvalidTokenException ignored) {
            // Token is not signed by the local key; try configured external IDPs below.
        }
        var issuer = tokenService.extractIssuer(token);
        var externalIdpService = externalIDPServices.getServiceForIssuer(issuer);
        if (externalIdpService == null) {
            throw new InvalidTokenException("No external IDP service found for issuer: " + issuer);
        }
        var keyId = tokenService.extractKeyId(token);
        var publicKey = externalIdpService.getJsonWebKey(keyId);
        return tokenService.decodeRenewToken(token, publicKey);
    }
}
