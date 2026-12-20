package dev.meak.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.*;

class JsonResponseTest {
    record Greeting(String message) {}

    @Produces(ContentType.JSON)
    public Greeting hello() {
        return new Greeting("Grüße");
    }

    @Test
    void writesObjectsAsJsonEvenWithoutExplicitCharset() throws Exception {
        var response = mock(HttpResponse.class);
        when(response.getContentType()).thenReturn(ContentType.JSON);
        new ResponseWriter(new Gson()).write(hello(), getClass().getMethod("hello"), mock(HttpRequest.class), response);
        verify(response).setBody("{\"message\":\"Grüße\"}".getBytes(StandardCharsets.UTF_8));
    }
}
