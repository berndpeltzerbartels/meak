package dev.meak.auth.ipdclient;

import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.http.client.RestClientFactory;

@Component
@RequiredArgsConstructor
class IDPClientFactoryImpl implements IDPClientFactory {

    private static final String CALLBACK_PATH = "/meak/auth/callback"; // TODO: Change it in all controllers
    private final RestClientFactory restClientFactory;
    private final Gson gson;

    @Override
    public IDPClient createConfiguredIDPClient(IDPClientConfig idpClientConfig, String localUrl) throws Exception {
        var client = new IDPClientImpl(restClientFactory.createRestClient(), idpClientConfig, authenticationCallbackUrl(idpClientConfig.getIdpId(), localUrl), gson);
        client.loadOpenIdConfig();
        client.loadPublicKeys();
        return client;
    }

    private String authenticationCallbackUrl(String idpId, String localUrl) {
        return localUrl + CALLBACK_PATH + "/" + idpId;
    }
}
