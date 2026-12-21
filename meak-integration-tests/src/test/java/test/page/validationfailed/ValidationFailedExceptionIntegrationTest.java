package test.page.validationfailed;

import dev.meak.context.IntegrationTestContext;
import dev.meak.http.RequestContext;
import dev.meak.server.ClientRequest;
import dev.meak.server.FrontendService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationFailedExceptionIntegrationTest {
    private IntegrationTestContext context;
    private FrontendService frontendService;

    @BeforeEach
    void setUp() {
        context = IntegrationTestContext.builder()
                .withPackage("test.page.validationfailed")
                .build();
        frontendService = context.getSingleton(FrontendService.class);
        RequestContext.createInstance(null, null);
    }

    @Test
    void actionValidationFailedExceptionBecomesValidatorMessages() {
        var response = frontendService.processActionRequest(actionRequest());

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getGlobalMessages())
                .containsExactly("Invalid username or password");
        assertThat(response.getValidatorMessages().getMessages())
                .containsEntry("/registration/passwordRepeat", "invalid");
        assertThat(response.getData()).containsEntry("value", "loaded");
    }

    @Test
    void bodyAttributesAndPageActionFeedbackReachTheBrowser() {
        var doc = context.openPage("/validation-failed.html").getDocument();
        assertThat(doc.getBody().getAttribute("class")).isEqualTo("auth-body");
        assertThat(doc.getBody().getAttribute("data-mode")).isEqualTo("register");
        assertThat(doc.getBody().getAttribute("data-dynamic")).isEqualTo("loaded");
        assertThat(doc.getBody().getAttribute("data-text")).isEqualTo("Dienst für Gäste");
        doc.getElementById("submit").click();
        assertThat(doc.getElementById("feedback").getInnerText()).isNotBlank();
    }

    private ClientRequest actionRequest() {
        var request = new ClientRequest();
        request.setPageId("/validation-failed.html");
        request.setPageUrl("/validation-failed.html");
        request.setAction("reject");
        request.setLocale(Locale.ENGLISH);
        request.setZoneId("Europe/London");
        return request;
    }
}
