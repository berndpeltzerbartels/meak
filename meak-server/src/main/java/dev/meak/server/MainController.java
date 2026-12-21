package dev.meak.server;


import lombok.RequiredArgsConstructor;
import dev.meak.UserContextImpl;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.http.*;
import dev.meak.resource.Resource;
import dev.meak.validation.ValidatorMessageResolver;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.function.Function;

import static java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME;

@Controller
@PublicResources("/public")
@RequiredArgsConstructor
public class MainController {

    private final FrontendService frontendService;
    private final SseEndpoint sseEndpoint;
    private final SseService sseService;
    private final UserSecurityService userSecurityService;
    private final ValidatorMessageResolver validatorMessageResolver;

    @Get("/meak/events")
    public void subscribeToEvents(@RequestHeader("X-Client-Id") String clientIdHeader,
                                  @UrlParameter("clientId") String clientIdParameter,
                                  @CookieValue("access_token") String accessToken,
                                  @CookieValue("refresh_token") String renewToken,
                                  HttpRequest request,
                                  HttpResponse response) {
        String clientId = clientIdHeader;
        if (clientId == null || clientId.isBlank()) {
            clientId = clientIdParameter;
        }
        if (clientId == null || clientId.isBlank()) {
            response.setStatusCode(400);
            response.setBody("Missing clientId");
            return;
        }
        var tokenStatus = new TokenStatus(accessToken, renewToken);
        String userId;
        try {
            userId = resolveUserId(tokenStatus);
        } catch (AuthenticationException e) {
            response.setStatusCode(401);
            return;
        }
        addTokenCookiesIfRenewed(response, tokenStatus);
        String finalClientId = clientId;
        sseEndpoint.open(request, response, emitter -> {
            sseService.registerEmitter(finalClientId, userId, emitter);
            emitter.send(": connected\n\n").whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    sseService.unregisterEmitter(finalClientId, emitter);
                }
            });
        }, emitter -> sseService.unregisterEmitter(finalClientId, emitter));
    }

    private String resolveUserId(TokenStatus tokenStatus) {
        var securityAttributes = new SecurityAttributesImpl(tokenStatus, userSecurityService);
        return securityAttributes.getUserId();
    }

    private void addTokenCookiesIfRenewed(HttpResponse response, TokenStatus tokenStatus) {
        if (!tokenStatus.isRenewed()) {
            return;
        }
        response.addSecureCookie("access_token", tokenStatus.getAccessToken(), tokenStatus.getExpiresIn());
        response.addSecureCookie("refresh_token", tokenStatus.getRenewToken(), tokenStatus.getRenewExpiresIn());
    }

    @Get("/meak/config")
    public ResponseEntity<?> getComponentConfig() {
        return ResponseEntity.ok(frontendService.getConfig());
    }

    @Get("/meak/messages")
    public ResponseEntity<?> getMessages(@UrlParameter("locale") String locale, HttpRequest request) {
        return ResponseEntity.ok(validatorMessageResolver.getMessages(resolveLocale(locale, request)));
    }

    private Locale resolveLocale(String locale, HttpRequest request) {
        if (locale != null && !locale.isBlank()) {
            return Locale.forLanguageTag(locale.replace('_', '-'));
        }
        return request.getLocale();
    }

    @Post("/meak/page/model")
    public ResponseEntity<?> getPageModel(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, @CookieValue("refresh_token") String renewToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setRenewToken(renewToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processModelDataRequest(request));
    }

    @Post("/meak/form/model")
    public ResponseEntity<?> getFormModel(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, @CookieValue("refresh_token") String renewToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setRenewToken(renewToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processFormDataRequest(request));
    }

    @Post("/meak/frontlet/model")
    public ResponseEntity<?> getFrontletModel(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, @CookieValue("refresh_token") String renewToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setRenewToken(renewToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processModelDataRequest(request));
    }

    @Post("/meak/page/action")
    public ResponseEntity<?> onPageLinkAction(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, @CookieValue("refresh_token") String renewToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setRenewToken(renewToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processActionRequest(request));
    }

    @Post("/meak/frontlet/action")
    public ResponseEntity<?> onFrontletLinkAction(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, @CookieValue("refresh_token") String renewToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setRenewToken(renewToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processActionRequest(request));
    }

    @Post("/meak/form/action")
    public ResponseEntity<?> onFormAction(@RequestBody ClientRequest request, @CookieValue("access_token") String accessToken, HttpRequest httpRequest) {
        request.setAccessToken(accessToken);
        request.setLocale(httpRequest.getLocale());
        return responseEntity(frontendService.processActionRequest(request));
    }

    @SuppressWarnings("unchecked")
    private <T> ResponseEntity<T> handleResourceResponse(Resource resource, String ifModifiedSinceStr, Function<Resource, T> contentExtractor) {
        long lastModified = resource.getLastModified();
        String cacheControl = "no-cache";
        Instant lastModifiedResource = Instant.ofEpochMilli(lastModified).truncatedTo(ChronoUnit.SECONDS);
        if (ifModifiedSinceStr != null && !ifModifiedSinceStr.isEmpty()) {
            Instant ifModifiedSince = parseHttpDate(ifModifiedSinceStr);
            if (ifModifiedSince != null && lastModifiedResource != null && !lastModifiedResource.isAfter(ifModifiedSince)) {
                return (ResponseEntity<T>) ResponseEntity.status(304)
                        .addHeader("Last-Modified", formatHttpDate(lastModifiedResource))
                        .addHeader("Cache-Control", cacheControl);
            }
        }
        T body = contentExtractor.apply(resource);
        var response = ResponseEntity.ok(body)
                .addHeader("Cache-Control", cacheControl);
        if (lastModifiedResource != null) {
            response.addHeader("Last-Modified", formatHttpDate(lastModifiedResource));
        }
        return response;
    }

    @Get("/meak/page/head")
    public ResponseEntity<String> getPageHead(@UrlParameter("pageId") String pageId, @RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getPageHead(pageId);
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }

    @Get("/meak/page/body")
    public ResponseEntity<String> getPageBody(@UrlParameter("pageId") String pageId, @RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getPageBody(pageId);
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }

    @Get("/meak/page/body-attributes")
    @ResponseHeader(name = "Content-Type", value = "application/json")
    public ResponseEntity<?> getBodyAttributes(@UrlParameter("pageId") String pageId, @RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getBodyAttributes(pageId);
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }

    @Get("/meak/frontlet/html")
    public ResponseEntity<String> getFrontletHtml(@UrlParameter("frontletId") String frontletId, @RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getFrontletHtml(frontletId);
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }

    @Get("/meak/include/html")
    public ResponseEntity<String> getIncludeHtml(@UrlParameter("key") String key, @RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getIncludeHtml(key);
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }

    @Get("/bundle.min.js")
    @ResponseHeader(name = "SourceMap", value = "/bundle.min.js.map")
    public ResponseEntity<String> getBundleJs(@RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getBundleJs();
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }


    @Get("/bundle.min.js.map")
    @ResponseHeader(name = "Content-Type", value = "application/json")
    public ResponseEntity<String> getBundleJsMap(@RequestHeader("If-Modified-Since") String ifModifiedSince) {
        Resource resource = frontendService.getBundleJsMap();
        return handleResourceResponse(resource, ifModifiedSince, Resource::getContent);
    }


    private ResponseEntity<?> responseEntity(ServerResponse serverResponse) {
        var tokenStatus = UserContextImpl.getInstance().getTokenStatus();
        var entity = ResponseEntity.status(serverResponse.getStatus()).body(serverResponse);
        if (tokenStatus.isRenewed()) {
            entity.addCookie("access_token", tokenStatus.getAccessToken(), tokenStatus.getExpiresIn())
                    .addCookie("refresh_token", tokenStatus.getRenewToken(), tokenStatus.getRenewExpiresIn());
        }
        return entity;
    }

    private Instant parseHttpDate(String httpDate) {
        try {
            return ZonedDateTime.parse(httpDate, RFC_1123_DATE_TIME).toInstant();
        } catch (Exception e) {
            return null;
        }
    }

    private String formatHttpDate(Instant instant) {
        return RFC_1123_DATE_TIME.format(instant.atZone(java.time.ZoneId.of("GMT")));
    }
}
