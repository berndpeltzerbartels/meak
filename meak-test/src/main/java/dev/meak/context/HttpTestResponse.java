package dev.meak.context;

import lombok.Getter;
import dev.meak.http.ContentType;
import dev.meak.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Getter
public class HttpTestResponse implements HttpResponse {

    private Integer statusCode;
    private String body;
    private ContentType contentType;
    private String redirectLocation;
    private final Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    @Override
    public void onUnhandledControllerFailure(Throwable failure) {
        PolyglotPromises.reportControllerFailure(failure);
    }

    @Override
    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    @Override
    public void setBody(byte[] body) {
        this.body = new String(body, StandardCharsets.UTF_8);
    }

    @Override
    public void setContentType(ContentType contentType) {
        this.contentType = contentType;
    }

    @Override
    public void addHeader(String name, String value) {
        headers.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
    }

    @Override
    public void addSecureCookie(String name, String value, Duration maxAge) {
        // Für Testzwecke wird dies oft vereinfacht.
        // Hier wird ein einfacher "Set-Cookie"-Header hinzugefügt.
        String cookieValue = String.format("%s=%s; Max-Age=%d; Secure; HttpOnly", name, value, maxAge.getSeconds());
        addHeader("Set-Cookie", cookieValue);
    }

    @Override
    public void sendRedirect(String location) {
        this.redirectLocation = location;
        setStatusCode(302); // Status für "Found" (temporäre Weiterleitung)
        addHeader("Location", location);
    }
}
