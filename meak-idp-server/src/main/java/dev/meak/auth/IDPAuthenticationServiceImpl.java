package dev.meak.auth;

import lombok.RequiredArgsConstructor;
import dev.meak.context.DefaultComponent;
import dev.meak.server.LocalUrlHolder;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@DefaultComponent
@RequiredArgsConstructor
class IDPAuthenticationServiceImpl implements IDPAuthenticationService {

    private final IDPService idpService;
    private final LocalUrlHolder localUrlHolder;
    private final IDPCodeStore idpCodeStore;
    private final LocalTokenService localTokenService;
    private final IDPCredentialService credentialService;


    /**
     * Logs in a user using the provided credentials.
     *
     * @param login the login credentials containing username and password
     * @param clientId the requesting client
     * @param nonce the optional request nonce
     * @return a unique authorization code for the user session
     * @throws InvalidCredentialsException if the provided credentials are invalid
     */
    @Override
    public String login(IDPServerLogin login, String clientId, String nonce) throws InvalidCredentialsException {
        if (!credentialService.validateUserCredentials(login.getUsername(), login.getPassword())) {
            throw new InvalidCredentialsException();
        }
        checkRedirectUrl(login.getUsername(), login.getRedirectUri());
        var client = idpService.findClientInfo(clientId).orElseThrow(InvalidStateParameterException::new);
        if (!client.getPermittedRedirectUrls().contains(login.getRedirectUri())) {
            throw new InvalidStateParameterException();
        }
        String code = UUID.randomUUID().toString();
        idpCodeStore.store(code, new IDPCodeStore.Grant(login.getUsername(), clientId, login.getRedirectUri(), nonce));
        return code;
    }

    /**
     * Checks if the provided redirect URL is valid for the given user ID.
     *
     * @param userId      the ID of the user
     * @param redirectUrl the redirect URL to validate
     * @throws InvalidRedirectUrlException if the redirect URL is not permitted for the user
     */
    @Override
    public void checkRedirectUrl(String userId, String redirectUrl) throws InvalidRedirectUrlException {
        if (!idpService.userAccount(userId)
                .map(IDPUserInfo::getClientId)
                .map(idpService::findClientInfo)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .map(IDPClientInfo::getPermittedRedirectUrls)
                .map(urls -> urls.contains(redirectUrl))
                .orElse(false)) {
            throw new InvalidRedirectUrlException(redirectUrl);
        }
    }

    @Override
    public IDPWellKnownOpenIdConfig getOpenIdConfigJson() {
        var config = new IDPWellKnownOpenIdConfig();
        config.setIssuer(localUrlHolder.getUrl());
        config.setJwksUri(localUrlHolder.getUrl() + "/.well-known/jwks.json"); // TODO create constants for these URLs
        config.setAuthorizationEndpoint(localUrlHolder.getUrl() + "/idp/login.html");
        config.setTokenEndpoint(localUrlHolder.getUrl() + "/meak/idp/tokens");
        // config.setUserInfoEndpoint(localUrlHolder.getUrl() + "/meak/idp/userinfo"); // TODO add to controller
        return config;
    }

    @Override
    public IDPTokenResponse provideTokens(IDPTokenRequest request) throws AuthenticationException {
        if (!request.getRedirectUri().startsWith("http")) {
            throw new AuthenticationException("Invalid redirect URI: " + request.getRedirectUri() + ". It must start with 'http(s)'.");
        }
        var clientInfo = idpService.findClientInfo(request.getClientId()).orElseThrow(() -> new AuthenticationException("Client not found: " + request.getClientId()));
        if (!credentialService.validateClientSecret(request.getClientId(), request.getClientSecret())) {
            throw new AuthenticationException("Invalid client secret for client: " + request.getClientId());
        }
        if (request.getCode() == null || request.getCode().isEmpty()) {
            throw new AuthenticationException("Missing or empty 'code' parameter in the request");
        }
        if (!clientInfo.getPermittedRedirectUrls().contains(request.getRedirectUri())) {
            throw new AuthenticationException("Invalid redirect URI: " + request.getRedirectUri());
        }
        var grant = idpCodeStore.consume(request.getCode());
        if (grant == null || !request.getClientId().equals(grant.clientId())
                || !request.getRedirectUri().equals(grant.redirectUri())) {
            throw new InvalidStateParameterException();
        }
        return generateTokenResponse(grant);
    }

    @Override
    public Collection<JsonWebKey> getPublicJsonWebKeys() {
        return localTokenService.getJsonWebKeys();
    }

    /**
     * Generates a new set of access and refresh tokens for the given user ID.
     *
     * @param grant the single-use authorization grant
     * @return an ApiTokens object containing the generated tokens
     * @throws AuthenticationException if the user is not found or token generation fails
     */

    private IDPTokenResponse generateTokenResponse(IDPCodeStore.Grant grant) throws AuthenticationException {
        String userId = grant.userId();
        IDPUserInfo userAccount = idpService.userAccount(userId).orElseThrow(() -> new AuthenticationException("User not found: " + userId));
        IDPConfig config = idpService.getConfig();

        AccessTokenClaims accessTokenClaims = idpService.accessTokenClaims(userId)
                .map(claims -> completeTokenClaims(claims, userAccount, config.getAccessTokenValidity()))
                .orElseThrow(() -> new AuthenticationException("Access token claims not found for user: " + userId));

        IDTokenClaims idTokenClaims = idpService.idTokenClaims(userId)
                .map(claims -> completeTokenClaims(claims, userAccount, config.getIdTokenValidity()))
                .orElseThrow(() -> new AuthenticationException("ID token claims not found for user: " + userId));
        RenewTokenClaims renewTokenClaims = completeTokenClaims(idpService.renewTokenClaims(userId), userAccount, config.getRefreshTokenValidity());

        renewTokenClaims.setJwtId(UUID.randomUUID().toString());
        idTokenClaims.setNonce(grant.nonce());
        idTokenClaims.setAudience(grant.clientId());
        idTokenClaims.setAuthorizedParty(grant.clientId());
        idTokenClaims.setClientId(grant.clientId());
        String accessToken = localTokenService.createToken(accessTokenClaims);
        String idToken = localTokenService.createToken(idTokenClaims);
        String refreshToken = localTokenService.createToken(renewTokenClaims);

        IDPTokenResponse tokenResponse = new IDPTokenResponse();
        tokenResponse.setAccessToken(accessToken);
        tokenResponse.setIdToken(idToken);
        tokenResponse.setRefreshToken(refreshToken);
        tokenResponse.setExpiresIn(config.getAccessTokenValidity().getSeconds());
        tokenResponse.setRefreshExpiresIn(config.getRefreshTokenValidity().getSeconds());
        return tokenResponse;
    }

    private <C extends TokenClaims> C completeTokenClaims(C tokenClaims, IDPUserInfo userAccount, Duration validity) {
        long issuedAtSeconds = Instant.now().getEpochSecond();
        tokenClaims.setUserId(userAccount.getUserId());
        tokenClaims.setIssuedAtSeconds(issuedAtSeconds);
        tokenClaims.setExpiresAtSeconds(issuedAtSeconds + validity.getSeconds());
        tokenClaims.setNotBeforeSeconds(issuedAtSeconds);
        tokenClaims.setClientId(userAccount.getClientId());
        tokenClaims.setIssuer(localUrlHolder.getUrl());
        return tokenClaims;
    }


}
