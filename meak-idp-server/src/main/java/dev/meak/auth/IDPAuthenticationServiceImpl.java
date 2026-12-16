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
     * @return a unique authorization code for the user session
     * @throws InvalidCredentialsException if the provided credentials are invalid
     */
    @Override
    public String login(IDPServerLogin login) throws InvalidCredentialsException {
        if (!credentialService.validateUserCredentials(login.getUsername(), login.getPassword())) {
            throw new InvalidCredentialsException();
        }
        String code = UUID.randomUUID().toString();
        idpCodeStore.store(code, login.getUsername());
        return code;
    }

    /**
     * Issues an access token based on the provided authorization code.
     *
     * @param code the authorization code received from the IDP server
     * @return an ApiTokens object containing the access and refresh tokens
     * @throws AuthenticationException if the code is invalid or expired
     */

    private IDPTokenResponse issueToken(String code) throws AuthenticationException {
        String userId = idpCodeStore.consume(code);
        if (userId == null) {
            throw new InvalidStateParameterException();
        }
        return generateTokenResponse(userId);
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
        return issueToken(request.getCode());
    }

    @Override
    public Collection<JsonWebKey> getPublicJsonWebKeys() {
        return localTokenService.getJsonWebKeys();
    }

    /**
     * Generates a new set of access and refresh tokens for the given user ID.
     *
     * @param userId the ID of the user for whom to generate tokens
     * @return an ApiTokens object containing the generated tokens
     * @throws AuthenticationException if the user is not found or token generation fails
     */

    private IDPTokenResponse generateTokenResponse(String userId) throws AuthenticationException {
        IDPUserInfo userAccount = idpService.userAccount(userId).orElseThrow(() -> new AuthenticationException("User not found: " + userId));
        IDPConfig config = idpService.getConfig();

        AccessTokenClaims accessTokenClaims = idpService.accessTokenClaims(userId)
                .map(claims -> completeTokenClaims(claims, userAccount, config.getAccessTokenValidity()))
                .orElseThrow(() -> new AuthenticationException("Access token claims not found for user: " + userId));

        IDTokenClaims idTokenClaims = idpService.idTokenClaims(userId)
                .map(claims -> completeTokenClaims(claims, userAccount, config.getIdTokenValidity()))
                .orElseThrow(() -> new AuthenticationException("ID token claims not found for user: " + userId));
        RenewTokenClaims renewTokenClaims = completeTokenClaims(idpService.renewTokenClaims(userId), userAccount, config.getRefreshTokenValidity());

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
