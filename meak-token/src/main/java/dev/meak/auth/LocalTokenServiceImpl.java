package dev.meak.auth;

import lombok.RequiredArgsConstructor;
import dev.meak.context.DefaultComponent;
import dev.meak.server.LocalUrlHolder;

import java.security.KeyPair;
import java.util.Collection;
import java.util.Set;

@DefaultComponent
@RequiredArgsConstructor
class LocalTokenServiceImpl implements LocalTokenService {

    private final TokenService tokenService;
    private final LocalKeyProvider localKeyProvider;
    private final LocalUrlHolder localUrlHolder;
    private final UserAccountService<UserAccount> userAccountService;

    @Override
    public Collection<JsonWebKey> getJsonWebKeys() {
        return localKeyProvider.getJsonWebKeys();
    }

    @Override
    public ApiTokens newTokens(String userId) {
        UserAccount userAccount = userAccountService.getUserAccount(userId).orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        return newTokens(userAccount);
    }

    @Override
    public ApiTokens newTokens(UserAccount userAccount) {
        String keyId = localKeyProvider.signingKeyId();
        KeyPair keyPair = localKeyProvider.getKeyPair(keyId);
        return tokenService.newTokens(userAccount, localUrlHolder.getUrl(), keyId, keyPair);
    }

    @Override
    public ApiTokens renewTokens(String renewToken) throws InvalidTokenException {
        return newTokens(resolveSessionAccount(renewToken));
    }

    @Override
    public UserAccount resolveSessionAccount(String renewToken) throws InvalidTokenException {
        RenewTokenClaims oldRenewTokenClaims = decodeRenewToken(renewToken);
        String userId = oldRenewTokenClaims.getUserId();
        if (!oldRenewTokenClaims.isLocalRefresh() || userId == null || userId.isBlank()) {
            throw new InvalidTokenException("Expected a local refresh token");
        }
        if (oldRenewTokenClaims.getExpiresAtSeconds() <= java.time.Instant.now().getEpochSecond()) {
            throw new TokenExpiredException();
        }
        if (UserServicePlaceholder.class.isInstance(userAccountService)) {
            return transientUserAccount(userId);
        }
        return userAccountService.getUserAccount(userId)
                .orElseThrow(() -> new InvalidTokenException("Account no longer available"));
    }

    @Override
    public RenewTokenClaims decodeRenewToken(String token) throws InvalidTokenException {
        String keyId = tokenService.extractKeyId(token);
        JsonWebKey jsonWebKey = localKeyProvider.getJsonWebKey(keyId);
        return tokenService.decodeRenewToken(token, jsonWebKey);
    }

    @Override
    public AccessTokenClaims decodeAccessToken(String token) throws InvalidTokenException {
        String keyId = tokenService.extractKeyId(token);
        JsonWebKey jsonWebKey = localKeyProvider.getJsonWebKey(keyId);
        return tokenService.decodeAccessToken(token, jsonWebKey);
    }

    @Override
    public String createToken(TokenClaims tokenClaims) {
        String keyId = localKeyProvider.signingKeyId();
        KeyPair keyPair = localKeyProvider.getKeyPair(keyId);
        return tokenService.createToken(tokenClaims, keyId, keyPair);
    }

    @Override
    public IDTokenClaims decodeIdToken(String idToken) {
        String keyId = tokenService.extractKeyId(idToken);
        JsonWebKey jsonWebKey = localKeyProvider.getJsonWebKey(keyId);
        return tokenService.decodeIdToken(idToken, jsonWebKey);
    }

    private UserAccount transientUserAccount(String userId) {
        var userAccount = new UserAccountImpl();
        userAccount.setUserId(userId);
        userAccount.setRoles(Set.of());
        return userAccount;
    }
}
