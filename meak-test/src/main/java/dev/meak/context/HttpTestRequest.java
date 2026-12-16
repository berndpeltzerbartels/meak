package dev.meak.context;

import dev.meak.http.ContentType;
import dev.meak.http.HttpMethod;
import dev.meak.http.HttpRequest;
import dev.meak.UploadedFile;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HttpTestRequest implements HttpRequest {

    private final HttpMethod method;
    private final String path;
    private final Map<String, String> queryParameters;
    private final byte[] body;
    private final Map<String, String> headers;
    private final ContentType contentType;
    private final Map<String, List<UploadedFile>> uploadedFiles;

    public HttpTestRequest(HttpMethod method, String uri, String requestJson, Map<String, String> headers) {
        this(method, uri, requestJson, headers, Map.of());
    }

    public HttpTestRequest(HttpMethod method, String uri, String requestJson, Map<String, String> headers, Map<String, List<UploadedFile>> uploadedFiles) {
        this.method = method;
        this.headers = headers != null ? new HashMap<>(headers) : new HashMap<>();
        this.body = requestJson != null ? requestJson.getBytes(StandardCharsets.UTF_8) : new byte[0];
        if (this.getHeader("Content-Type") == null) {
            this.headers.put("Content-Type", uploadedFiles == null || uploadedFiles.isEmpty()
                    ? ContentType.JSON_UTF8.getValue()
                    : ContentType.MULTIPART_FORM_DATA.getValue());
        }
        this.uploadedFiles = uploadedFiles == null ? Map.of() : Map.copyOf(uploadedFiles);
        String tempPath = uri;
        int queryIndex = uri.indexOf('?');
        if (queryIndex != -1) {
            tempPath = uri.substring(0, queryIndex);
            String query = uri.substring(queryIndex + 1);
            this.queryParameters = parseUrlEncoded(query);
        } else {
            this.queryParameters = Map.of();
        }
        this.path = tempPath;
        this.contentType = ContentType.fromValue(getHeader("Content-Type"));
    }

    private Map<String, String> parseUrlEncoded(String encodedString) {
        if (encodedString == null || encodedString.isEmpty()) {
            return new HashMap<>();
        }
        Map<String, String> parameters = new HashMap<>();
        String[] pairs = encodedString.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            String key = idx > 0 ? URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8) : pair;
            String value = idx > 0 && pair.length() > idx + 1 ? URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8) : null;
            parameters.put(key, value);
        }
        return parameters;
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public Map<String, String> getQueryParameters() {
        return Collections.unmodifiableMap(queryParameters);
    }

    @Override
    public byte[] getBody() {
        return body;
    }

    @Override
    public String getBodyAsString() {
        return HttpRequest.super.getBodyAsString();
    }

    @Override
    public ContentType getContentType() {
        return contentType;
    }

    @Override
    public int getContentLength() {
        return body.length;
    }

    @Override
    public String getHeader(String name) {
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    @Override
    public HttpMethod getHttpMethod() {
        return method;
    }


    @Override
    public Map<String, String> getFormParameters() {
        if (contentType == ContentType.FORM_URLENCODED) {
            return Collections.unmodifiableMap(parseUrlEncoded(new String(body, StandardCharsets.UTF_8)));
        }
        if (contentType == ContentType.MULTIPART_FORM_DATA) {
            return Map.of("meak-request", new String(body, StandardCharsets.UTF_8));
        }
        return Map.of();
    }

    @Override
    public Map<String, List<UploadedFile>> getUploadedFiles() {
        return uploadedFiles;
    }

    @Override
    public Locale getLocale() {
        String languageTag = getHeader("Accept-Language");
        return languageTag != null ? Locale.forLanguageTag(languageTag.split(",")[0]) : Locale.getDefault();
    }

    @Override
    public String getSuffix() {
        return HttpRequest.super.getSuffix();
    }

    @Override
    public String getRemoteHost() {
        return "localhost";
    }

    @Override
    public void addHeader(String name, String value) {
        headers.put(name, value);
    }
}
