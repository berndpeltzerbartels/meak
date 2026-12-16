package dev.meak.http.client;

import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Component
@RequiredArgsConstructor
class RestClientFactoryImpl implements RestClientFactory {

    private final HttpClientFactory httpClientFactory;
    private final Gson gson;

    @Override
    public RestClient createRestClient(String serverUrl) throws HttpClientException {
        return new RestClientImpl(httpClientFactory.createHttpClient(serverUrl), gson);
    }

    @Override
    public RestClient createRestClient() throws HttpClientException {
        return new RestClientImpl(httpClientFactory.createHttpClient(), gson);
    }
}
