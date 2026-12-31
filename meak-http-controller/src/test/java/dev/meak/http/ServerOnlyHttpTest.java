package dev.meak.http;

import com.google.gson.annotations.SerializedName;
import dev.meak.ServerOnly;
import dev.meak.context.EventEmitter;
import dev.meak.gson.GsonFactory;
import dev.meak.utils.lang.FieldUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ServerOnlyHttpTest {
    static class User {
        String name;

        @ServerOnly @SerializedName(value = "privileged", alternate = "legacy")
        boolean admin = true;
    }

    record Tree(Map<String, String> labels, Map<String, User> children, @ServerOnly int quota) {}

    @Controller("/account")
    static class Endpoint {
        int calls;

        @Post("/tree")
        @Produces(ContentType.JSON)
        public Tree tree(@RequestBody Tree value) { calls++; return value; }

        @Post("/json")
        @Produces(ContentType.JSON)
        public User json(@RequestBody User user) { calls++; return user; }

        @Post("/batch")
        @Produces(ContentType.JSON)
        public List<User> batch(@RequestBody List<User> users) { calls++; return users; }

        @Post("/form")
        @Produces(ContentType.FORM_URLENCODED)
        public User form(@RequestBody(BodyType.FORM_URLENCODED) User user) { calls++; return user; }
    }

    private final Endpoint endpoint = new Endpoint();
    private final RestControllerServiceImpl service = new RestControllerServiceImpl();

    @BeforeEach
    void init() {
        var gson = new GsonFactory().gson();
        FieldUtil.setFieldValue(service, "gson", gson);
        FieldUtil.setFieldValue(service, "responseWriter", new ResponseWriter(gson));
        FieldUtil.setFieldValue(service, "controllers", List.of(endpoint));
        FieldUtil.setFieldValue(service, "eventEmitter", mock(EventEmitter.class));
        FieldUtil.setFieldValue(service, "httpFilters", new TreeSet<>());
        service.initMethods();
    }

    private HttpResponse post(String path, String body, Map<String, String> params) {
        var request = mock(HttpRequest.class);
        var response = mock(HttpResponse.class);
        when(request.getHttpMethod()).thenReturn(HttpMethod.POST);
        when(request.getPath()).thenReturn("/account/" + path);
        when(request.getSuffix()).thenReturn("");
        when(request.getFormParameters()).thenReturn(params);
        when(request.getContentLength()).thenReturn(body.length());
        when(request.getBodyAsString()).thenReturn(body);
        when(response.getContentType()).thenReturn(path.equals("form") ? ContentType.FORM_URLENCODED : ContentType.JSON);
        service.doInvocation(request, response);
        return response;
    }

    @Test
    void rejectsForbiddenNameBeforeParsingItsValue() {
        var response = post("json", "{\"legacy\":", Map.of());
        verify(response).setStatusCode(400);
        verify(response).setBody("{\"errors\":{\"$\":[\"server.only\"]}}");
        assertEquals(0, endpoint.calls);
    }

    @Test
    void scopesGuardsToTypedObjectsAndRejectsTrailingData() {
        String valid = "{\"labels\":{\"quota\":\"ok\"},\"ignored\":{\"quota\":7},\"children\":{\"admin\":{\"name\":\"Ada\"}}}";
        for (String invalid : List.of(valid + " {}", valid.replace("\"name\"", "\"legacy\""),
                valid.substring(0, valid.length() - 1) + ",\"quota\":null}")) {
            verify(post("tree", invalid, Map.of())).setStatusCode(400);
        }
        assertEquals(0, endpoint.calls);
        post("tree", valid, Map.of());
        assertEquals(1, endpoint.calls);
    }

    @Test
    void rejectsInputBeforeInvocationEvenWithoutValidation() {
        for (String key : List.of("admin", "privileged", "legacy")) {
            verify(post("json", "{\"" + key + "\":null}", Map.of())).setStatusCode(400);
            verify(post("form", "", Map.of(key, "false"))).setStatusCode(400);
            verify(post("batch", "[{\"" + key + "\":true}]", Map.of())).setStatusCode(400);
        }
        assertEquals(0, endpoint.calls);
    }

    @Test
    void allowsOrdinaryInputAndOmitsServerFieldsFromBothResponses() {
        verify(post("json", "{\"name\":\"Ada\"}", Map.of())).setBody("{\"name\":\"Ada\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        verify(post("form", "", Map.of("name", "Ada"))).setBody("name=Ada".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(2, endpoint.calls);
    }
}
