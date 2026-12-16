package dev.meak.spring;

import jakarta.servlet.FilterChain;
import dev.meak.UploadConfiguration;
import dev.meak.http.ContentType;
import dev.meak.http.RestControllerService;
import dev.meak.http.UploadLimitExceededException;
import dev.meak.server.FrontendService;
import dev.meak.server.LocalUrlHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpringFilterTest {

    private final FrontendService frontendService = mock(FrontendService.class);
    private final RestControllerService restControllerService = mock(RestControllerService.class);
    private final LocalUrlHolder localUrlHolder = mock(LocalUrlHolder.class);
    private final UploadConfiguration uploadConfiguration = mock(UploadConfiguration.class);
    private final FilterChain chain = mock(FilterChain.class);
    private final SpringFilter filter = new SpringFilter();

    @BeforeEach
    void setUp() {
        filter.setFrontendService(frontendService);
        filter.setRestControllerService(restControllerService);
        filter.setLocalUrlHolder(localUrlHolder);
        filter.setUploadConfiguration(uploadConfiguration);
        when(localUrlHolder.localUrlIsSet()).thenReturn(true);
        when(uploadConfiguration.getMaxRequestSize()).thenReturn(1024L);
    }

    @Test
    void htmlControllerResponseWinsBeforeFrontendShellFallback() throws Exception {
        var request = new MockHttpServletRequest("GET", "/counter.html");
        var response = new MockHttpServletResponse();
        when(frontendService.getRootPageHtml()).thenReturn("<html>shell</html>");

        org.mockito.Mockito.doAnswer(invocation -> {
            SpringFilter.HttpResponseImpl httpResponse = invocation.getArgument(1);
            httpResponse.setStatusCode(200);
            httpResponse.setContentType(ContentType.TEXT_HTML_UTF8);
            httpResponse.setBody("<html>controller</html>".getBytes(StandardCharsets.UTF_8));
            return null;
        }).when(restControllerService).doInvocation(any(), any());

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("controller");
        assertThat(response.getContentAsString()).doesNotContain("shell");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void htmlRequestFallsBackToFrontendShellAfterControllerNotFound() throws Exception {
        var request = new MockHttpServletRequest("GET", "/deep-link.html");
        var response = new MockHttpServletResponse();
        when(frontendService.getRootPageHtml()).thenReturn("<html>shell</html>");

        org.mockito.Mockito.doAnswer(invocation -> {
            SpringFilter.HttpResponseImpl httpResponse = invocation.getArgument(1);
            httpResponse.setStatusCode(404);
            return null;
        }).when(restControllerService).doInvocation(any(), any());

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("shell");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void rejectsOversizedRequestBeforeControllerOrMultipartParsing() throws Exception {
        var request = new MockHttpServletRequest("POST", "/upload");
        request.setContent(new byte[1025]);
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        verify(restControllerService, never()).doInvocation(any(), any());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void springHttpRequestRejectsUnknownLengthBodyWhileReading() {
        var request = new MockHttpServletRequest("POST", "/api/body") {
            @Override
            public int getContentLength() {
                return -1;
            }

            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(new byte[1025]);

        var springRequest = new SpringHttpRequest(request, uploadConfiguration);

        assertThatThrownBy(springRequest::getBody)
                .isInstanceOf(UploadLimitExceededException.class);
    }
}
