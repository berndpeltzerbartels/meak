package dev.meak.http.client;


import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Component
@RequiredArgsConstructor
class HttpClientFactoryImpl implements HttpClientFactory {
    @Override
    public HttpClient createHttpClient(String serverUrl) {
        return new HttpClientImpl(serverUrl);
    }

    @Override
    public HttpClient createHttpClient() {
        return new HttpClientImpl("");
    }
}
