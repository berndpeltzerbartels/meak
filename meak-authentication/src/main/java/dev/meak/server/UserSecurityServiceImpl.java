package dev.meak.server;


import lombok.RequiredArgsConstructor;
import dev.meak.auth.*;
import dev.meak.auth.idp.ExternalIDPServices;
import dev.meak.auth.idp.ExternalIDPTokens;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.AppContext;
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
    private final AppContext appContext;


    private final AccessTokenCache accessTokenCache;

    @Override
    public void update(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        if (tokenStatus.getAccessToken() == null || tokenStatus.getAccessToken().isEmpty()) {
            securityAttributes.setRoles(new HashSet<>());
            return;
        }

        try {
            // Attempt to use the existing access token
            updateUserContextWithValidAccessToken(tokenStatus, securityAttributes);
        } catch (TokenExpiredException e) {
            // If expired, renew it
            renewTokensAndUpdateContext(tokenStatus, securityAttributes);
        } catch (InvalidTokenException e) {
            // Token is invalid (e.g., bad signature after key rotation).
            // Treat as an anonymous user without throwing an exception.
            securityAttributes.setUserId(null);
            securityAttributes.setRoles(new HashSet<>());
        }
    }

    private void updateUserContextWithValidAccessToken(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        AccessTokenClaims claims = accessTokenCache.getClaims(tokenStatus.getAccessToken(), this::decodeAccessToken);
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
        String issuer = tokenService.extractIssuer(tokenStatus.getAccessToken());
        renewExternalTokens(tokenStatus, securityAttributes, issuer);
    }

    private void renewLocalTokens(TokenStatus tokenStatus, SecurityAttributes securityAttributes) {
        String userId = tokenService.extractUserId(tokenStatus.getAccessToken());
        var userAccountService = appContext.getOptionalSingleton(UserAccountService.class)
                .orElseThrow(() -> new IllegalStateException("UserAccountService not found in AppContext"));
        var userAccount = (UserAccount) userAccountService.getUserAccount(userId).orElseThrow();
        var tokens = localTokenService.renewTokens(tokenStatus.getRenewToken());
        tokenStatus.setAccessToken(tokens.getAccessToken());
        tokenStatus.setRenewToken(tokens.getRenewToken());
        tokenStatus.setExpiresIn(tokens.getAccessTokenExpiresIn());
        tokenStatus.setRenewExpiresIn(tokens.getRenewTokenExpiresIn());
        securityAttributes.setUserId(userId);
        securityAttributes.setRoles(userAccount.getRoles());
    }

    private void renewExternalTokens(TokenStatus tokenStatus, SecurityAttributes securityAttributes, String issuer) {
        var externalIdpService = externalIDPServices.getServiceForIssuer(issuer);
        if (externalIdpService == null) {
            throw new IllegalStateException("No external IDP service found for issuer: " + issuer);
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
            throw new IllegalStateException("No external IDP service found for issuer: " + issuer);
        }
        var keyId = tokenService.extractKeyId(token);
        var publicKey = externalIdpService.getJsonWebKey(keyId);
        return tokenService.decodeRenewToken(token, publicKey);
    }
}
