package test.page.forms.validation.annotation;

import dev.meak.context.IntegrationTestContext;
import dev.meak.gson.GsonFactory;
import dev.meak.http.RequestContext;
import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.HtmlFile;
import dev.meak.Page;
import dev.meak.UserContext;
import dev.meak.server.ClientRequest;
import dev.meak.server.ServerResponse;
import dev.meak.server.FrontendServiceImpl;
import dev.meak.validation.LabelKey;
import dev.meak.validation.MinLength;
import dev.meak.validation.MaxLength;
import dev.meak.validation.Validate;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.lang.reflect.AnnotatedElement;
import java.util.List;
import java.util.Locale;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static dev.meak.gson.JsonMap.of;
import static org.assertj.core.api.Assertions.assertThat;

class AnnotationValidationTest {

    private IntegrationTestContext context;
    private FrontendServiceImpl frontendService;

    static class TestModel {
        @NotNegative
        @LabelKey("order.total")
        int total = -5;

        @NotNegative
        @LabelKey("order.vat")
        int vat = -2;

        @NotNegative
        @LabelKey("order.springDiscount")
        int springDiscount = -1;
    }


    @BeforeEach
    void setUp() {
        context = IntegrationTestContext.builder()
                .withSingleton(TestPage.class)
                .withSingleton(TestRecordPage.class)
                .withSingleton(DiscountPage.class)
                .withSingleton(LengthPage.class)
                .build();
        frontendService = context.getSingleton(FrontendServiceImpl.class);
        RequestContext.createInstance(null, null);
    }

    @Test
    void notNegativeValidationMessageWithLabel() {
        var model = new TestModel();
        var request = new ClientRequest();
        request.setPageId("/test.html");
        request.setPageUrl("/test.html");
        request.setAction("save");
        request.setFormData(of("formObject", new GsonFactory().gson().toJson(model)));
        request.setZoneId("Europe/Berlin");
        request.setLocale(Locale.GERMAN);

        var response = frontendService.processActionRequest(request);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages().values())
                .contains("negativ");
        assertThat(response.getValidatorMessages().getGlobalMessages()).containsExactlyInAnyOrder(
                "Der Wert für \"Gesamtpreis\" darf nicht negativ sein",
                "Der Wert für \"Umsatzsteuer\" darf nicht negativ sein",
                "Der Wert für \"aktueller Frühlingsrabatt\" darf nicht negativ sein"
        );
    }

    @Test
    void customValidationAnnotationAndLabelKeyWorkOnRecordComponents() {
        var model = new TestRecordModel(-5, -2, -1);
        var request = new ClientRequest();
        request.setPageId("/record-test.html");
        request.setPageUrl("/record-test.html");
        request.setAction("save");
        request.setFormData(of("formObject", new GsonFactory().gson().toJson(model)));
        request.setZoneId("Europe/Berlin");
        request.setLocale(Locale.GERMAN);

        var response = frontendService.processActionRequest(request);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages().values())
                .contains("negativ");
        assertThat(response.getValidatorMessages().getGlobalMessages()).containsExactlyInAnyOrder(
                "Der Wert für \"Gesamtpreis\" darf nicht negativ sein",
                "Der Wert für \"Umsatzsteuer\" darf nicht negativ sein",
                "Der Wert für \"aktueller Frühlingsrabatt\" darf nicht negativ sein"
        );
    }

    @Test
    void customValidationAnnotationWorksOnFormObject() {
        var model = new DiscountForm(80, 120);
        var request = new ClientRequest();
        request.setPageId("/discount-test.html");
        request.setPageUrl("/discount-test.html");
        request.setAction("save");
        request.setFormData(of("formObject", new GsonFactory().gson().toJson(model)));
        request.setZoneId("Europe/Berlin");
        request.setLocale(Locale.GERMAN);

        var response = frontendService.processActionRequest(request);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages())
                .containsEntry("/formObject", "discount exceeds subtotal");
        assertThat(response.getValidatorMessages().getGlobalMessages())
                .containsExactly("Discount must not exceed subtotal");
    }

    @Test
    void minLengthValidationMessageInterpolatesConfiguredLength() {
        var model = new LengthForm("short");
        var response = submitLengthForm(model);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages())
                .containsEntry("/formObject/description", "Mindestlänge ist 8");
    }

    @Test
    void maxLengthValidationMessageInterpolatesConfiguredLength() {
        var model = new LengthForm("longer than twelve");
        var response = submitLengthForm(model);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages())
                .containsEntry("/formObject/description", "Höchstlänge ist 12");
    }

    @Test
    void maxLengthRejectsOversizedCollectionsAndArrays() {
        var model = new LengthForm("abcdefgh", List.of("a", "b"), new String[]{"a", "b"}, new int[]{1, 2});
        var response = submitLengthForm(model);

        assertThat(response.getStatus()).isEqualTo(422);
        assertThat(response.getValidatorMessages().getMessages())
                .containsEntry("/formObject/tags", "Höchstlänge ist 1")
                .containsEntry("/formObject/names", "Höchstlänge ist 1")
                .containsEntry("/formObject/numbers", "Höchstlänge ist 1");
    }

    @Test
    void maxLengthAcceptsLimitsInclusively() {
        var model = new LengthForm("abcdefghijkl", List.of("one"), new String[]{"one"}, new int[]{1});
        assertThat(submitLengthForm(model).getStatus()).isEqualTo(200);
    }

    private ServerResponse submitLengthForm(LengthForm model) {
        var request = new ClientRequest();
        request.setPageId("/min-length-test.html");
        request.setPageUrl("/min-length-test.html");
        request.setAction("save");
        request.setFormData(of("formObject", new GsonFactory().gson().toJson(model)));
        request.setZoneId("Europe/Berlin");
        request.setLocale(Locale.GERMAN);

        return frontendService.processActionRequest(request);
    }

    record TestRecordModel(
            @NotNegative
            @LabelKey("order.total")
            int total,

            @NotNegative
            @LabelKey("order.vat")
            int vat,

            @NotNegative
            @LabelKey("order.springDiscount")
            int springDiscount
    ) {
    }

    @Retention(RUNTIME)
    @Target(TYPE)
    @Validate(
            validatorClass = DiscountValidator.class,
            messageKey = "validation.discount",
            globalMessageKey = "validation.discount.global"
    )
    @interface ValidDiscount {
    }

    @ValidDiscount
    record DiscountForm(int subtotal, int discount) {
    }

    record LengthForm(@MinLength(8) @MaxLength(12) String description,
                      @MaxLength(1) List<String> tags,
                      @MaxLength(1) String[] names,
                      @MaxLength(1) int[] numbers) {
        LengthForm(String description) {
            this(description, List.of(), new String[0], new int[0]);
        }
    }

    static class DiscountValidator implements Validator<DiscountForm> {
        @Override
        public void validate(DiscountForm value, AnnotatedElement target, UserContext userContext)
                throws ValidatorException {
            if (value.discount() > value.subtotal()) {
                throw new ValidatorException();
            }
        }
    }

    @Page("/record-test.html")
    @HtmlFile("/TestPage.html")
    static class TestRecordPage {

        @Action
        void save(@FormData("formObject") TestRecordModel model) {
            // Validation happens before this action can use the record DTO.
        }
    }

    @Page("/discount-test.html")
    @HtmlFile("/TestPage.html")
    static class DiscountPage {

        @Action
        void save(@FormData("formObject") DiscountForm form) {
            // Object validation happens before this action can use the DTO.
        }
    }

    @Page("/min-length-test.html")
    @HtmlFile("/TestPage.html")
    static class LengthPage {

        @Action
        void save(@FormData("formObject") LengthForm form) {
            // Validation happens before this action can use the DTO.
        }
    }
}
