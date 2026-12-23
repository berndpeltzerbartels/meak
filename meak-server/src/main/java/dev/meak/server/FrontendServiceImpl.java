package dev.meak.server;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import dev.meak.UserContextCreatedEvent;
import dev.meak.UserContextImpl;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.AccessForbiddenException;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.Component;
import dev.meak.context.EventEmitter;
import dev.meak.js.JavascriptProvider;
import dev.meak.resource.Resource;

import java.time.ZoneId;
import java.util.Collection;
import java.util.function.BiConsumer;

/**
 * Encapsulates all methods, required by the framework's controller.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FrontendServiceImpl implements FrontendService {

    private final ControllerService controllerService;
    private final ClientConfigService configService;
    private final ResourceService resourceService;
    private final JavascriptProvider javascriptProvider;
    private final UserSecurityService userSecurityService;
    private final Collection<RequestFilter> requestFilters;
    private final EventEmitter eventEmitter;

    @Override
    public ClientConfig getConfig() {
        return configService.getConfig();
    }

    @Override
    public ServerResponse processActionRequest(ClientRequest request) {
        addRequestAttributes(request, TokenStatus.Use.ACTION);
        return applyFilterChain(request, controllerService::processActionRequest);
    }

    @Override
    public ServerResponse processModelDataRequest(ClientRequest request) {
        addRequestAttributes(request, TokenStatus.Use.MODEL);
        return applyFilterChain(request, controllerService::processModelDataRequest);
    }

    @Override
    public ServerResponse processFormDataRequest(ClientRequest request) {
        addRequestAttributes(request, TokenStatus.Use.MODEL);
        return applyFilterChain(request, controllerService::processFormDataRequest);
    }

    @Override
    public Resource getPageHead(String id) {
        return resourceService.getPageHead(id);
    }

    @Override
    public Resource getPageBody(String id) {
        return resourceService.getPageBody(id);
    }

    @Override
    public Resource getBodyAttributes(String id) {
        return resourceService.getBodyAttributes(id);
    }

    @Override
    public Resource getFrontletHtml(String id) {
        return resourceService.getFrontletHtml(id);
    }

    @Override
    public Resource getIncludeHtml(String key) {
        return resourceService.getIncludeHtml(key);
    }

    @Override
    public String getRootPageHtml() {
        return resourceService.getRootPageHtml();
    }


    @Override
    public Resource getBundleJs() {
        return javascriptProvider.getCompressedJavascript();
    }

    @Override
    public Resource getBundleJsMap() {
        return javascriptProvider.getSourceMap();
    }

    private void addRequestAttributes(ClientRequest request, TokenStatus.Use use) throws AuthenticationException {
        var tokenStatus = new TokenStatus(request.getAccessToken(), request.getRenewToken(), use);
        var userContext = UserContextImpl.getInstance();
        userContext.setClientId(request.getClientId());
        userContext.setLocale(request.getLocale());
        userContext.setZoneId(ZoneId.of(request.getZoneId()));
        userContext.setSecurityAttributes(new SecurityAttributesImpl(tokenStatus, userSecurityService));
        userContext.setTokenStatus(tokenStatus);
        eventEmitter.emitEvent(new UserContextCreatedEvent(userContext));
    }

    private ServerResponse applyFilterChain(ClientRequest request, BiConsumer<ClientRequest, ServerResponse> requestHandler) {
        var response = new ServerResponse();
        var filterChain = new RequestFilterChain(requestHandler, requestFilters);
        filterChain.doFilter(request, response, filterChain);
        response = filterChain.getServerResponse();
        try {
            requestHandler.accept(request, response);
        } catch (AuthenticationException e) {
            throw new AccessForbiddenException(request.getPageUrl());
        }
        return response;
    }

}
