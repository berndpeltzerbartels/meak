package dev.meak.spring;

import dev.meak.UserContext;
import dev.meak.Authenticated;
import dev.meak.Roles;
import dev.meak.UserContextImpl;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.IntegrationTestContext;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.RequestContext;
import dev.meak.http.ResponseEntity;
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

    @Controller
    static class IdentityController {
        @Get("/identity")
        ResponseEntity<String> identity() {
            var user = UserContext.getInstance();
            return ResponseEntity.ok(user.isAuthenticated() ? user.getUserId() : "anonymous");
        }
    }

    @Controller
    @Authenticated
    static class ProtectedController {
        @Get("/profile")
        ResponseEntity<String> profile(UserContext user) {
            assertThat(user).isSameAs(UserContext.getInstance());
            return ResponseEntity.ok(user.getUserId());
        }

        @Roles("ADMIN")
        @Get("/admin")
        ResponseEntity<?> admin() {
            return ResponseEntity.noContent();
        }
    }

    @Test
    void checksControllerAndMethodAccessBeforeCallingTheHandler() throws Exception {
        UserSecurityService security = (token, attributes) -> {
            if ("member".equals(token.getAccessToken())) attributes.setUserId("bob");
            if ("admin".equals(token.getAccessToken())) {
                attributes.setUserId("alice");
                attributes.setRoles(java.util.Set.of("ADMIN"));
            }
        };
        var context = IntegrationTestContext.builder().withoutPackage("dev.meak.sql")
                .withoutPackage("dev.meak.ddl").withSingleton(ProtectedController.class)
                .withMock(UserSecurityService.class, security).build();
        filter.setRestControllerService(context.getSingleton(RestControllerService.class));
        assertThat(get("/admin", "admin").getStatus()).isEqualTo(204);
        assertThat(get("/admin", null).getStatus()).isEqualTo(401);
        assertThat(get("/admin", "member").getStatus()).isEqualTo(403);
        assertThat(get("/profile", "member").getContentAsString()).isEqualTo("bob");
        assertThat(get("/profile", null).getStatus()).isEqualTo(401);
        verify(chain, never()).doFilter(any(), any());
    }

    private MockHttpServletResponse get(String path, String token) throws Exception {
        var request = new MockHttpServletRequest("GET", path);
        if (token != null) request.addHeader("Cookie", "access_token=" + token);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }

    @Test
    void clearsStaleUserBeforeDispatchAndAfterAnException() {
        var context = IntegrationTestContext.builder().withoutPackage("dev.meak.sql")
                .withoutPackage("dev.meak.ddl").withSingleton(IdentityController.class).build();
        filter.setRestControllerService(context.getSingleton(RestControllerService.class));
        UserContextImpl.getInstance().setClientId("previous-request");
        var response = new MockHttpServletResponse();
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/identity") {
            @Override
            public String getHeader(String name) {
                if ("Cookie".equalsIgnoreCase(name)) {
                    assertThat(UserContext.getInstance().getClientId()).isNull();
                    UserContextImpl.getInstance().setClientId("failed-request");
                    throw new IllegalStateException("cookie read failed");
                }
                return super.getHeader(name);
            }
        }, response, chain)).isInstanceOf(IllegalStateException.class).hasMessage("cookie read failed");
        assertThat(UserContext.getInstance().getClientId()).isNull();
        assertThat(RequestContext.getInstance()).isNull();
    }

    @Test
    void isolatesUsersAcrossServletRequestsAndBeforeSpringFallback() throws Exception {
        UserSecurityService security = (token, attributes) -> {
            if ("test-cookie".equals(token.getAccessToken())) attributes.setUserId("alice");
        };
        var context = IntegrationTestContext.builder().withoutPackage("dev.meak.sql")
                .withoutPackage("dev.meak.ddl").withSingleton(IdentityController.class)
                .withMock(UserSecurityService.class, security).build();
        filter.setRestControllerService(context.getSingleton(RestControllerService.class));
        for (String cookie : new String[]{"test-cookie", "", "invalid", "test-cookie"}) {
            var request = new MockHttpServletRequest("GET", "/identity");
            if (!cookie.isEmpty()) request.addHeader("Cookie", "access_token=" + cookie);
            var response = new MockHttpServletResponse();
            filter.doFilter(request, response, chain);
            assertThat(response.getContentAsString()).isEqualTo(cookie.equals("test-cookie") ? "alice" : "anonymous");
            assertThat(RequestContext.getInstance()).isNull();
            assertThat(UserContext.getInstance().isAuthenticated()).isFalse();
        }
        var missing = new MockHttpServletRequest("GET", "/other");
        filter.doFilter(missing, new MockHttpServletResponse(), (req, res) -> {
            assertThat(RequestContext.getInstance()).isNull();
            assertThat(UserContext.getInstance().isAuthenticated()).isFalse();
        });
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
