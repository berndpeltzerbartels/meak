package test.http;

import dev.meak.context.HttpTestRequest;
import dev.meak.context.HttpTestResponse;
import dev.meak.context.IntegrationTestContext;
import dev.meak.http.BearerToken;
import dev.meak.http.BodyType;
import dev.meak.http.ContentType;
import dev.meak.http.Controller;
import dev.meak.http.CookieValue;
import dev.meak.http.Delete;
import dev.meak.http.Get;
import dev.meak.http.Head;
import dev.meak.http.HttpMethod;
import dev.meak.http.Options;
import dev.meak.http.PathVariable;
import dev.meak.http.Post;
import dev.meak.http.Produces;
import dev.meak.http.PublicResources;
import dev.meak.http.Put;
import dev.meak.http.RequestBody;
import dev.meak.http.RequestHeader;
import dev.meak.http.ResponseHeader;
import dev.meak.http.RestControllerService;
import dev.meak.http.Trace;
import dev.meak.http.UrlParameter;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HttpAnnotationTest {
    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withBasePackageClass(Probe.class).build();

    @Controller("/probe")
    @PublicResources("/probe-assets")
    static class Probe {
        record Note(String text) {}

        @Post("/notes")
        @Produces(ContentType.JSON)
        Note create(@RequestBody Note note) {
            return new Note("created " + note.text());
        }

        @Put("/notes/{id}")
        String replace(@PathVariable("id") long id, @RequestBody(BodyType.TEXT) String text) {
            return "updated " + id + " " + text;
        }

        @Delete("/notes/{id}")
        String remove(@PathVariable("id") long id) {
            return "deleted " + id;
        }

        @Get("/info")
        String info(@UrlParameter("q") String query, @RequestHeader("X-Language") String language,
                    @CookieValue("theme") String theme, @BearerToken(optional = true) String token) {
            return query + "/" + language + "/" + theme + "/" + ("sample".equals(token) ? "known" : "guest");
        }

        @Head("/notes")
        @ResponseHeader(name = "X-Notes", value = "available")
        String head() {
            return "body omitted for HEAD";
        }

        @Options("/notes")
        @ResponseHeader(name = "Allow", value = "POST, HEAD, OPTIONS")
        String options() {
            return "";
        }

        @Trace("/notes")
        String trace() {
            return "trace";
        }
    }

    @Test
    void postBindsJsonAndProducesJson() {
        var response = new HttpTestResponse();
        context.getSingleton(RestControllerService.class).doInvocation(
                new HttpTestRequest(HttpMethod.POST, "/probe/notes", "{\"text\":\"draft\"}", Map.of()), response);
        assertThat(response.getStatusCode()).isEqualTo(200);
        assertThat(response.getContentType()).isEqualTo(ContentType.JSON);
        assertThat(response.getBody()).isEqualTo("{\"text\":\"created draft\"}");
    }

    @Test
    void routesUpdatesAndDeletesOnTheSamePath() {
        var update = context.invokeBackend("PUT", "/probe/notes/42", Map.of("Content-Type", "text/plain"), "new text");
        assertThat(update.getResponseText()).isEqualTo("updated 42 new text");
        assertThat(context.invokeBackend("DELETE", "/probe/notes/42").getResponseText()).isEqualTo("deleted 42");
    }

    @Test
    void decodesQueryAndBindsHeadersCookieAndOptionalBearerToken() {
        var response = context.invokeBackend("GET", "/probe/info?q=two%20words", Map.of(
                "X-Language", "de", "Cookie", "other=x; theme=dark", "Authorization", "Bearer sample"));
        assertThat(response.getResponseText()).isEqualTo("two words/de/dark/known");
        var guest = context.invokeBackend("GET", "/probe/info?q=one", Map.of("X-Language", "en", "Cookie", "theme=light"));
        assertThat(guest.getResponseText()).isEqualTo("one/en/light/guest");
    }

    @Test
    void headKeepsFixedHeadersAndSuppressesBody() {
        var head = context.invokeBackend("HEAD", "/probe/notes");
        assertThat(head.getStatus()).isEqualTo(200);
        assertThat(head.getResponseHeader("x-notes")).isEqualTo("available");
        assertThat(head.getResponseText()).isNullOrEmpty();
    }

    @Test
    void optionsAndTraceUseTheirOwnHandlers() {
        var options = context.invokeBackend("OPTIONS", "/probe/notes");
        assertThat(options.getResponseHeader("Allow")).isEqualTo("POST, HEAD, OPTIONS");
        assertThat(context.invokeBackend("TRACE", "/probe/notes").getResponseText()).isEqualTo("trace");
    }

    @Test
    void servesFilesFromTheDeclaredResourceDirectory() {
        var asset = context.invokeBackend("GET", "/probe.txt");
        assertThat(asset.getStatus()).isEqualTo(200);
        assertThat(asset.getResponseText().strip()).isEqualTo("probe content");
    }
}
