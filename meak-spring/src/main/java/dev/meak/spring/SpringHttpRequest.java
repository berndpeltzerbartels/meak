package dev.meak.spring;


import jakarta.servlet.http.HttpServletRequest;
import dev.meak.UploadConfiguration;
import dev.meak.UploadedFile;
import dev.meak.http.ContentType;
import dev.meak.http.HttpMethod;
import dev.meak.http.HttpRequest;
import dev.meak.http.UploadLimitExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class SpringHttpRequest implements HttpRequest {

    private final HttpServletRequest request;
    private final UploadConfiguration uploadConfiguration;
    private byte[] body;

    public SpringHttpRequest(HttpServletRequest request, UploadConfiguration uploadConfiguration) {
        this.request = request;
        this.uploadConfiguration = uploadConfiguration;
    }

    @Override
    public String getPath() {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    @Override
    public Map<String, String> getQueryParameters() {
        return request.getParameterMap().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue()[0]));
    }

    @Override
    public byte[] getBody() {
        if (body == null) {
            try {
                body = readBodyWithinLimit();
            } catch (IOException e) {
                throw new RuntimeException("Could not read request body", e);
            }
        }
        return body;
    }

    @Override
    public String getBodyAsString() {
        return new String(getBody(), StandardCharsets.UTF_8);
    }

    @Override
    public ContentType getContentType() {
        String contentTypeHeader = request.getContentType();
        if (contentTypeHeader == null) {
            return null;
        }
        for (ContentType ct : ContentType.values()) {
            if (contentTypeHeader.toLowerCase().startsWith(ct.getValue().toLowerCase())) {
                return ct;
            }
        }
        return null;
    }

    @Override
    public int getContentLength() {
        return request.getContentLength();
    }

    @Override
    public String getHeader(String name) {
        return request.getHeader(name) != null ? request.getHeader(name) : "";
    }

    @Override
    public HttpMethod getHttpMethod() {
        return HttpMethod.valueOf(request.getMethod().toUpperCase());
    }

    @Override
    public Map<String, String> getFormParameters() {
        ContentType contentType = getContentType();
        if (contentType == ContentType.FORM_URLENCODED || contentType == ContentType.MULTIPART_FORM_DATA) {
            return getQueryParameters(); // Servlet API combines query and form params in getParameterMap
        }
        return Map.of();
    }

    @Override
    public Map<String, List<UploadedFile>> getUploadedFiles() {
        if (!(request instanceof MultipartHttpServletRequest multipartRequest)) {
            return Map.of();
        }
        return multipartRequest.getMultiFileMap().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().stream()
                        .map(this::toUploadedFile)
                        .toList()));
    }

    private UploadedFile toUploadedFile(MultipartFile file) {
        try {
            return new UploadedFile(file.getName(), file.getOriginalFilename(), file.getContentType(), file.getBytes());
        } catch (IOException e) {
            throw new RuntimeException("Could not read uploaded file '" + file.getOriginalFilename() + "'", e);
        }
    }

    private byte[] readBodyWithinLimit() throws IOException {
        long maxRequestSize = uploadConfiguration.getMaxRequestSize();
        long contentLength = request.getContentLengthLong();
        if (contentLength > maxRequestSize) {
            throw requestLimitExceeded(maxRequestSize);
        }

        long limit = Math.min(maxRequestSize, Integer.MAX_VALUE - 1L);
        int bufferSize = (int) Math.min(8192L, Math.max(1L, limit + 1L));
        long total = 0;
        byte[] buffer = new byte[bufferSize];
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        var input = request.getInputStream();
        int read;
        while ((read = input.read(buffer, 0, (int) Math.min(buffer.length, limit + 1 - total))) != -1) {
            total += read;
            if (total > limit) {
                throw requestLimitExceeded(maxRequestSize);
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private UploadLimitExceededException requestLimitExceeded(long maxRequestSize) {
        return new UploadLimitExceededException("Request body exceeds the maximum size of " + maxRequestSize + " bytes");
    }

    @Override
    public Locale getLocale() {
        return request.getLocale();
    }

    @Override
    public String getSuffix() {
        return HttpRequest.super.getSuffix();
    }

    @Override
    public String getRemoteHost() {
        return request.getRemoteHost();
    }

    @Override
    public void addHeader(String name, String value) {
        throw new UnsupportedOperationException("Cannot add header to HttpServletRequest");
    }

    @Override
    public boolean isSecure() {
        return request.isSecure() || HttpRequest.super.isSecure();
    }
}
