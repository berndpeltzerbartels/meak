package dev.meak.http.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.QueryStringDecoder;
import io.netty.handler.codec.http.multipart.Attribute;
import io.netty.handler.codec.http.multipart.DefaultHttpDataFactory;
import io.netty.handler.codec.http.multipart.FileUpload;
import io.netty.handler.codec.http.multipart.HttpPostRequestDecoder;
import io.netty.handler.codec.http.multipart.InterfaceHttpData;
import dev.meak.UploadConfiguration;
import dev.meak.UploadedFile;
import dev.meak.http.ContentType;
import dev.meak.http.HttpMethod;
import dev.meak.http.HttpRequest;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class NettyHttpRequest implements HttpRequest {

    private final FullHttpRequest request;
    private final ChannelHandlerContext ctx;
    private final QueryStringDecoder queryStringDecoder;
    private final UploadConfiguration uploadConfiguration;


    private String cachedBody;
    private Map<String, String> queryParameters;
    private Map<String, String> formParameters;
    private Map<String, List<UploadedFile>> uploadedFiles;

    public NettyHttpRequest(FullHttpRequest request, ChannelHandlerContext ctx, UploadConfiguration uploadConfiguration) {
        this.request = Objects.requireNonNull(request, "request");
        this.ctx = Objects.requireNonNull(ctx, "ctx");
        this.uploadConfiguration = Objects.requireNonNull(uploadConfiguration, "uploadConfiguration");
        queryStringDecoder = new QueryStringDecoder(request.uri(), StandardCharsets.UTF_8);
    }

    @Override
    public HttpMethod getHttpMethod() {
        return HttpMethod.valueOf(request.method().name());
    }

    public Channel getChannel() {
        return ctx.channel();
    }

    @Override
    public String getPath() {
        String uri = request.uri();
        int q = uri.indexOf('?');
        return q >= 0 ? uri.substring(0, q) : uri;
    }

    @Override
    public String getBodyAsString() {
        if (cachedBody != null) {
            return cachedBody;
        }
        if (!request.content().isReadable()) {
            cachedBody = "";
            return cachedBody;
        }
        cachedBody = request.content().toString(StandardCharsets.UTF_8);
        return cachedBody;
    }

    @Override
    public ContentType getContentType() {
        return request.headers().get("Content-Type") != null ?
                ContentType.fromValue(request.headers().get("Content-Type")) :
                null;
    }

    @Override
    public int getContentLength() {
        return request.content().readableBytes();
    }

    @Override
    public String getHeader(String name) {
        return request.headers().get(name);
    }

    @Override
    public Map<String, String> getQueryParameters() {
        if (queryParameters == null) {
            queryParameters = parseQueryParameters(request.uri());
        }
        return queryParameters;
    }

    @Override
    public byte[] getBody() {
        byte[] bytes = new byte[request.content().readableBytes()];
        request.content().getBytes(request.content().readerIndex(), bytes);
        return bytes;
    }

    @Override
    public Map<String, String> getFormParameters() {
        if (formParameters == null) {
            parseBodyDataIfPresent();
        }
        return formParameters;
    }

    @Override
    public Map<String, List<UploadedFile>> getUploadedFiles() {
        if (uploadedFiles == null) {
            parseBodyDataIfPresent();
        }
        return uploadedFiles;
    }

    @Override
    public Locale getLocale() {
        String acceptLanguage = request.headers().get("Accept-Language");
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return Locale.getDefault();
        }
        int comma = acceptLanguage.indexOf(',');
        String tag = (comma >= 0 ? acceptLanguage.substring(0, comma) : acceptLanguage).trim();
        return tag.isEmpty() ? Locale.getDefault() : Locale.forLanguageTag(tag);
    }

    /**
     * Returns the client IP (supports reverse proxies via X-Forwarded-For).
     */
    @Override
    public String getRemoteHost() {
        String xff = request.headers().get("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            int comma = xff.indexOf(',');
            return (comma > 0 ? xff.substring(0, comma) : xff).trim();
        }

        if (ctx.channel().remoteAddress() instanceof InetSocketAddress addr && addr.getAddress() != null) {
            return addr.getAddress().getHostAddress();
        }
        return "unknown";
    }

    @Override
    public void addHeader(String name, String value) {
        request.headers().add(name, value);
    }

    @Override
    public boolean isSecure() {
        return HttpRequest.super.isSecure();
    }

    private Map<String, String> parseQueryParameters(String uri) {
        QueryStringDecoder decoder = new QueryStringDecoder(uri, StandardCharsets.UTF_8);
        Map<String, List<String>> params = decoder.parameters();
        if (params.isEmpty()) {
            return Map.of();
        }

        Map<String, String> flat = new HashMap<>(params.size());
        for (var e : params.entrySet()) {
            List<String> values = e.getValue();
            flat.put(e.getKey(), (values == null || values.isEmpty()) ? null : values.get(0));
        }
        return Collections.unmodifiableMap(flat);
    }

    private void parseBodyDataIfPresent() {
        formParameters = Map.of();
        uploadedFiles = Map.of();
        String ct = request.headers().get("Content-Type");
        if (ct == null) {
            return;
        }

        String lower = ct.toLowerCase(Locale.ROOT);
        boolean isFormUrlEncoded = lower.startsWith(ContentType.FORM_URLENCODED.getValue());
        if (isFormUrlEncoded) {
            formParameters = parseFormUrlEncodedParameters();
            return;
        }
        if (lower.startsWith("multipart/form-data")) {
            parseMultipartData();
        }
    }

    private Map<String, String> parseFormUrlEncodedParameters() {
        String body = getBodyAsString();
        if (body.isBlank()) {
            return Map.of();
        }

        // Parse "a=1&b=2" via QueryStringDecoder trick by prefixing "?".
        QueryStringDecoder decoder = new QueryStringDecoder("?" + body, StandardCharsets.UTF_8);
        Map<String, List<String>> params = decoder.parameters();
        if (params.isEmpty()) {
            return Map.of();
        }

        Map<String, String> flat = new HashMap<>(params.size());
        for (var e : params.entrySet()) {
            List<String> values = e.getValue();
            flat.put(e.getKey(), (values == null || values.isEmpty()) ? null : values.get(0));
        }
        return Collections.unmodifiableMap(flat);
    }

    private void parseMultipartData() {
        Map<String, String> textParts = new HashMap<>();
        Map<String, List<UploadedFile>> files = new HashMap<>();
        var factory = new DefaultHttpDataFactory(false);
        HttpPostRequestDecoder decoder = null;
        try {
            decoder = new HttpPostRequestDecoder(factory, request);
            for (InterfaceHttpData data : decoder.getBodyHttpDatas()) {
                if (data instanceof Attribute attribute) {
                    textParts.put(attribute.getName(), attribute.getValue());
                } else if (data instanceof FileUpload upload && upload.isCompleted()) {
                    byte[] bytes = upload.get();
                    var uploadedFile = new UploadedFile(upload.getName(), upload.getFilename(), upload.getContentType(), bytes);
                    files.computeIfAbsent(upload.getName(), ignored -> new ArrayList<>()).add(uploadedFile);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not parse multipart request", e);
        } finally {
            if (decoder != null) {
                decoder.destroy();
            }
        }
        formParameters = Collections.unmodifiableMap(textParts);
        uploadedFiles = files.entrySet().stream()
                .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }
}
