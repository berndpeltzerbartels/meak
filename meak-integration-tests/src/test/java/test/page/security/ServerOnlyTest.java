package test.page.security;

import dev.meak.UploadedFile;
import dev.meak.context.HttpTestRequest;
import dev.meak.context.HttpTestResponse;
import dev.meak.context.IntegrationTestContext;
import dev.meak.http.HttpMethod;
import dev.meak.http.RestControllerService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ServerOnlyTest {
    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withSingleton(ServerOnlyPage.class).build();

    private HttpTestResponse post(String path, String fields) {
        var response = new HttpTestResponse();
        String json = """
                {"clientId":"account-test","pageId":"/server-only.html","pageUrl":"/server-only.html",
                 "zoneId":"UTC","action":"save","formBinding":"account","formData":{"account":%s}}
                """.formatted(fields);
        context.getSingleton(RestControllerService.class).doInvocation(
                new HttpTestRequest(HttpMethod.POST, "/meak/" + path, json, Map.of()), response);
        return response;
    }

    @Test
    void filtersRawModelFormAndActionResponses() {
        for (String endpoint : new String[]{"page/model", "form/model", "form/action"}) {
            var response = post(endpoint, "{\"name\":\"Ada\"}");
            assertThat(response.getStatusCode()).as(endpoint).isEqualTo(200);
            assertThat(response.getBody()).as(endpoint).contains("Ada").doesNotContain("private-value", "passwordHash");
        }
        assertThat(context.getSingleton(ServerOnlyPage.class).saves).isOne();
    }

    @Test
    void rejectsForgedFormBeforeCallingAction() {
        var response = post("form/action", "{\"name\":\"Ada\",\"passwordHash\":\"forged\"}");
        assertThat(context.getSingleton(ServerOnlyPage.class).saves).isZero();
        assertThat(response.getStatusCode()).isIn(401, 403);
    }

    @Test
    void refusesMultipartBindingEvenWhenUploadUsesAnotherName() {
        var file = new UploadedFile("file", "test.txt", "text/plain", new byte[]{65});
        var request = new HttpTestRequest(HttpMethod.POST, "/meak/form/action", """
                {"clientId":"upload-test","pageId":"/server-only.html","pageUrl":"/server-only.html",
                 "zoneId":"UTC","action":"upload","formBinding":"attachment","formData":{"attachment":{}}}
                """, Map.of(), Map.of("file", List.of(file)));
        var response = new HttpTestResponse();
        context.getSingleton(RestControllerService.class).doInvocation(request, response);
        assertThat(context.getSingleton(ServerOnlyPage.class).saves).isZero();
        assertThat(response.getStatusCode()).isIn(401, 403);
    }
}
