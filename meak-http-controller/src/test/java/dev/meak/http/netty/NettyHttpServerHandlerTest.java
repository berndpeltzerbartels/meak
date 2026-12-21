package dev.meak.http.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.DefaultHttpContent;
import io.netty.handler.codec.http.DefaultHttpRequest;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.DefaultHttpResponse;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.HttpResponseStatus;
import dev.meak.UploadConfiguration;
import dev.meak.http.ContentType;
import dev.meak.http.RestControllerService;
import dev.meak.server.LocalUrlHolder;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NettyHttpServerHandlerTest {

    @Test
    void explicit404PreservesJsonAndHeaders() {
        var service = mock(RestControllerService.class);
        doAnswer(call -> {
            NettyHttpResponse response = call.getArgument(1);
            response.setStatusCode(404);
            response.setContentType(ContentType.JSON);
            response.setBody("{\"missing\":true}");
            response.addHeader("X-Example", "yes");
            return null;
        }).when(service).doInvocation(any(), any());
        var channel = new EmbeddedChannel(new NettyHttpServerHandler(mock(dev.meak.http.HttpFrontendHandler.class),
                service, mock(NettyResourceHandler.class), mock(LocalUrlHolder.class), uploadConfiguration()));
        channel.writeInbound(new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.GET, "/"));
        FullHttpResponse response = channel.readOutbound();
        try {
            assertThat(response.status()).isEqualTo(HttpResponseStatus.NOT_FOUND);
            assertThat(response.headers().get(HttpHeaderNames.CONTENT_TYPE)).startsWith("application/json");
            assertThat(response.headers().get("X-Example")).isEqualTo("yes");
            assertThat(response.content().toString(StandardCharsets.UTF_8)).isEqualTo("{\"missing\":true}");
        } finally {
            response.release();
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void rootPathFallsBackToFrontendShellWhenNoControllerMatches() {
        var restControllerService = mock(RestControllerService.class);
        doAnswer(invocation -> {
            NettyHttpResponse response = invocation.getArgument(1);
            response.markUnmatchedRoute();
            response.setStatusCode(404);
            return null;
        }).when(restControllerService).doInvocation(any(), any());

        var frontendHandler = mock(dev.meak.http.HttpFrontendHandler.class);
        when(frontendHandler.getRootPageHtml("/")).thenReturn(Optional.of("<html>shell</html>"));

        var handler = new NettyHttpServerHandler(
                frontendHandler,
                restControllerService,
                mock(NettyResourceHandler.class),
                mock(LocalUrlHolder.class),
                uploadConfiguration()
        );
        var channel = new EmbeddedChannel(handler);
        var request = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.GET, "/");

        channel.writeInbound(request);

        FullHttpResponse response = channel.readOutbound();
        assertThat(response.status()).isEqualTo(HttpResponseStatus.OK);
        assertThat(response.content().toString(StandardCharsets.UTF_8)).isEqualTo("<html>shell</html>");
    }

    @Test
    void externallyHandledStreamingResponseIsNotWrittenAgain() {
        var restControllerService = mock(RestControllerService.class);
        doAnswer(invocation -> {
            NettyHttpRequest request = invocation.getArgument(0);
            NettyHttpResponse response = invocation.getArgument(1);
            request.getChannel().writeAndFlush(new DefaultHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK));
            response.setStatusCode(200);
            response.markHandledExternally();
            return null;
        }).when(restControllerService).doInvocation(any(), any());

        var handler = new NettyHttpServerHandler(
                mock(dev.meak.http.HttpFrontendHandler.class),
                restControllerService,
                mock(NettyResourceHandler.class),
                mock(LocalUrlHolder.class),
                uploadConfiguration()
        );
        var channel = new EmbeddedChannel(handler);
        var request = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.GET, "/meak/events?clientId=test");

        channel.writeInbound(request);

        Object streamingResponse = channel.readOutbound();
        Object extraResponse = channel.readOutbound();
        assertThat(streamingResponse).isInstanceOf(DefaultHttpResponse.class);
        assertThat(extraResponse).isNull();
    }

    @Test
    void internalServerErrorFallbackUsesJsonErrorFormat() throws Exception {
        var handler = new NettyHttpServerHandler(
                mock(dev.meak.http.HttpFrontendHandler.class),
                mock(RestControllerService.class),
                mock(NettyResourceHandler.class),
                mock(LocalUrlHolder.class),
                uploadConfiguration()
        );

        FullHttpResponse response = handler.createInternalServerError();

        var body = response.content().toString(StandardCharsets.UTF_8);
        assertThat(response.status()).isEqualTo(HttpResponseStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.headers().get(HttpHeaderNames.CONTENT_TYPE)).isEqualTo(ContentType.JSON_UTF8.getValue());
        assertThat(body).isEqualTo("{\"message\":\"Internal Server Error\"}");
    }

    @Test
    void oversizedAggregatedRequestIsRejectedWithPayloadTooLarge() {
        var handler = new NettyHttpServerHandler(
                mock(dev.meak.http.HttpFrontendHandler.class),
                mock(RestControllerService.class),
                mock(NettyResourceHandler.class),
                mock(LocalUrlHolder.class),
                uploadConfiguration()
        );
        var channel = new EmbeddedChannel(new HttpObjectAggregator(8), handler);
        var request = new DefaultHttpRequest(
                HttpVersion.HTTP_1_1,
                HttpMethod.POST,
                "/meak/form/action"
        );

        channel.writeInbound(request);
        channel.writeInbound(new DefaultHttpContent(Unpooled.copiedBuffer("0123456789", StandardCharsets.UTF_8)));

        FullHttpResponse response = channel.readOutbound();
        assertThat(response.status()).isEqualTo(HttpResponseStatus.REQUEST_ENTITY_TOO_LARGE);
    }

    private UploadConfiguration uploadConfiguration() {
        UploadConfiguration uploadConfiguration = mock(UploadConfiguration.class);
        when(uploadConfiguration.getMaxRequestSize()).thenReturn(1024L);
        when(uploadConfiguration.getMaxFileSize()).thenReturn(1024L);
        return uploadConfiguration;
    }
}
