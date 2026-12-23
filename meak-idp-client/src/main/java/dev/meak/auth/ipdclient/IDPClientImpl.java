package dev.meak.auth.ipdclient;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import dev.meak.auth.*;
import dev.meak.http.client.RestClient;
import dev.meak.http.client.HttpClientException;
import dev.meak.idp.IDPResponse;

import java.time.Clock;
import java.util.HashMap;

import static java.net.URLEncoder.encode;
import static java.nio.charset.StandardCharsets.UTF_8;

@RequiredArgsConstructor
class IDPClientImpl implements IDPClient {

    @Getter
    private final RestClient restClient;
    private final IDPClientConfig idpClientConfig;
    private final String redirectUri;
    private final Gson gson;
    private final SigningKeyCache publicKeys = new SigningKeyCache(Clock.systemUTC(), this::fetchPublicKeys);
    @Getter
    private IDPWellKnownOpenIdConfig openIdConfig;

    @Override
    public IDPResponse fetchNewTokens(@NonNull String code) throws AuthenticationException {
        try {
            String formBody = "grant_type=authorization_code" +
                    "&code=" + encode(code, UTF_8) +
                    "&redirect_uri=" + encode(redirectUri, UTF_8) +
                    "&client_id=" + encode(idpClientConfig.getClientId(), UTF_8) + // TODO scope ? Not required by OpenID Connect, but might be useful for IDP-specific scopes.
                    "&client_secret=" + encode(idpClientConfig.getClientSecret(), UTF_8) +
                    "&scope=" + encode(idpClientConfig.getScope(), UTF_8);

            var httpClient = restClient.getHttpClient();
            var headers = new HashMap<String, String>();
            headers.put("Content-Type", "application/x-www-form-urlencoded");
            headers.put("Accept", "application/json");

            var response = httpClient.doPost(getOpenIdConfig().getTokenEndpoint(), formBody, headers);

            if (response.getStatusCode() != 200) {
                throw new AuthenticationException("Failed to request tokens from IDP. Status: " + response.getStatusCode() + ", provider: " + getIdpId());
            }
            return IDPResponse.fromOAuth2Json(response.getContent());
        } catch (AuthenticationException e) {
            throw e;
        } catch (HttpClientException | RuntimeException e) {
            throw new AuthenticationException("Failed to request tokens from provider " + getIdpId());
        }
    }

    @Override
    public ApiTokens fetchRenewedTokens(@NonNull String refreshToken) throws AuthenticationException {
        try {
            String formBody = "grant_type=refresh_token" +
                    "&refresh_token=" + encode(refreshToken, UTF_8) +
                    "&client_id=" + encode(idpClientConfig.getClientId(), UTF_8) +
                    "&client_secret=" + encode(idpClientConfig.getClientSecret(), UTF_8) +
                    "&scope=" + encode(idpClientConfig.getScope(), UTF_8);

            var httpClient = restClient.getHttpClient();
            var headers = new HashMap<String, String>();
            headers.put("Content-Type", "application/x-www-form-urlencoded");
            headers.put("Accept", "application/json");

            var response = httpClient.doPost(getOpenIdConfig().getTokenEndpoint(), formBody, headers);

            if (response.getStatusCode() != 200) {
                throw new AuthenticationException("Failed to renew tokens from IDP. Status: " + response.getStatusCode() + ", provider: " + getIdpId());
            }
            return gson.fromJson(response.getContent(), ApiTokens.class);
        } catch (AuthenticationException e) {
            throw e;
        } catch (HttpClientException | RuntimeException e) {
            throw new AuthenticationException("Failed to renew tokens from provider " + getIdpId());
        }
    }

    @Override
    public UserAccount fetchUserInfo(@NonNull String accessToken) throws AuthenticationException {
        try {
            var httpClient = restClient.getHttpClient();
            var headers = new HashMap<String, String>();
            headers.put("Authorization", "Bearer " + accessToken);
            headers.put("Accept", "application/json");

            var response = httpClient.doGet(getOpenIdConfig().getUserInfoEndpoint(), headers);

            if (response.getStatusCode() != 200) {
                throw new AuthenticationException("Failed to fetch user info from IDP. Status: " + response.getStatusCode() + ", provider: " + getIdpId());
            }

            return gson.fromJson(response.getContent(), UserAccountImpl.class);
        } catch (AuthenticationException e) {
            throw e;
        } catch (HttpClientException | RuntimeException e) {
            throw new AuthenticationException("Failed to fetch user info from provider " + getIdpId());
        }
    }

    @Override
    public String getIdpId() {
        return idpClientConfig.getIdpId();
    }


    @Override
    public String getAuthorizationEndpoint() {
        return getOpenIdConfig().getAuthorizationEndpoint();
    }

    @Override
    public String getIssuer() {
        return getOpenIdConfig().getIssuer();
    }


    @Override
    public void loadOpenIdConfig() throws Exception {
        String issuer = idpClientConfig.getIdpServerUrl();
        IDPWellKnownOpenIdConfig discovery;
        try {
            discovery = restClient.get(issuer.replaceFirst("/$", "") + "/.well-known/openid-configuration", IDPWellKnownOpenIdConfig.class);
        } catch (HttpClientException | RuntimeException e) {
            throw new AuthenticationException("Failed to load discovery for provider " + getIdpId());
        }
        if (discovery == null || !issuer.equals(discovery.getIssuer())) {
            throw new AuthenticationException("Unexpected discovery issuer for provider " + getIdpId());
        }
        openIdConfig = discovery;
    }

    @Override
    public void loadPublicKeys() throws AuthenticationException {
        publicKeys.load();
    }

    @Override
    public JsonWebKey getPublicKey(String kid) {
        return publicKeys.get(kid);
    }

    private IDPPublicKeyResponse fetchPublicKeys() throws AuthenticationException {
        try {
            var httpClient = restClient.getHttpClient();
            var headers = new HashMap<String, String>();
            headers.put("Accept", "application/json");

            var response = httpClient.doGet(getOpenIdConfig().getJwksUri(), headers);

            if (response.getStatusCode() != 200) {
                throw new AuthenticationException("Failed to fetch public keys (JWKS) from IDP. Status: " + response.getStatusCode() + ", provider: " + getIdpId());
            }

            var json = JsonParser.parseString(response.getContent());
            if (json.isJsonObject()) {
                return gson.fromJson(json, IDPPublicKeyResponse.class);
            }
            var keyResponse = new IDPPublicKeyResponse();
            if (json.isJsonArray()) {
                keyResponse.setKeys(java.util.Arrays.asList(gson.fromJson(json, JsonWebKey[].class)));
                return keyResponse;
            }
            throw new AuthenticationException("Invalid JWKS response from provider " + getIdpId());
        } catch (AuthenticationException e) {
            throw e;
        } catch (HttpClientException | RuntimeException e) {
            throw new AuthenticationException("Failed to fetch public keys (JWKS) from provider " + getIdpId());
        }
    }

}
