package dev.meak.server;

import dev.meak.UserContextImpl;
import dev.meak.auth.token.TokenStatus;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.context.Component;
import dev.meak.http.HttpRequest;
import dev.meak.http.HttpUserContextInitializer;
import lombok.RequiredArgsConstructor;

import java.time.ZoneId;
import java.util.Map;

@Component
@RequiredArgsConstructor
class HttpUserContextInitializerImpl implements HttpUserContextInitializer {
    private final UserSecurityService security;

    @Override
    public void initialize(HttpRequest request, Map<String, String> cookies) {
        // Like model requests, HTTP reads may resolve a session but do not rotate cookies.
        var tokens = new TokenStatus(cookies.get("access_token"), cookies.get("refresh_token"), TokenStatus.Use.MODEL);
        var user = UserContextImpl.getInstance();
        user.setLocale(request.getLocale());
        user.setZoneId(ZoneId.systemDefault());
        user.setTokenStatus(tokens);
        user.setSecurityAttributes(new SecurityAttributesImpl(tokens, security));
    }
}
