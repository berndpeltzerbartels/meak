package dev.meak.http;

import dev.meak.context.ReadinessCheck;
import java.util.Collection;

final class HealthEndpoints {
    private HealthEndpoints() {}

    static boolean handle(HttpRequest request, HttpResponse response, Collection<ReadinessCheck> checks) {
        if (request.getHttpMethod() != HttpMethod.GET) return false;
        String path = request.getPath();
        if (!"/health/live".equals(path) && !"/health/ready".equals(path)) return false;
        boolean up = "/health/live".equals(path) || ready(checks);
        response.setContentType(ContentType.JSON);
        response.setStatusCode(up ? 200 : 503);
        response.addHeader("Cache-Control", "no-store");
        response.setBody(up ? "{\"status\":\"UP\"}" : "{\"status\":\"DOWN\"}");
        return true;
    }

    private static boolean ready(Collection<ReadinessCheck> checks) {
        try {
            for (var check : checks) {
                if (!check.ready()) return false;
            }
            return true;
        } catch (Exception unavailable) {
            return false;
        }
    }
}
