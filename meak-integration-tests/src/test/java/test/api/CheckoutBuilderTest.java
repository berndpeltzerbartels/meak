package test.api;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.DomAssert;
import dev.meak.test.dom.Element;
import org.junit.jupiter.api.Test;
import test.api.rates.PriceList;
import test.api.shop.CheckoutPage;
import test.api.shop.MultipleChoicePage;

import java.lang.annotation.Retention;
import java.util.ArrayList;

import static java.lang.annotation.RetentionPolicy.RUNTIME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

class CheckoutBuilderTest {
    @Retention(RUNTIME) @interface Configuration {}
    @Retention(RUNTIME) @interface Factory {}
    @Retention(RUNTIME) @interface Wire {}
    @Retention(RUNTIME) @interface Ready {}

    @Configuration
    static class TestConfiguration {
        @Wire PriceList prices;
        int price;

        @Ready
        void initialize() {
            price = prices.price();
        }

        @Factory
        CheckoutPage.Currency currency() {
            return new CheckoutPage.Currency();
        }
    }

    @Test
    void customAnnotationsAndExplicitPriceListSurvivePackageExclusion() {
        var prices = new PriceList() {
            @Override public int price() { return 12; }
        };
        var orders = new ArrayList<CheckoutPage.Order>();
        var context = IntegrationTestContext.builder()
                .withPackage("test.api")
                .withoutBasePackageClass(PriceList.class)
                .withSingleton(prices)
                .withComponentAnnotation(Configuration.class)
                .withBeanMethodAnnotation(Factory.class)
                .withBeanInitAnnotation(Ready.class)
                .withDependencyFieldAnnotation(Wire.class)
                .withSingleton(CheckoutPage.Calculator.class)
                .withMock(CheckoutPage.Orders.class, (CheckoutPage.Orders) orders::add)
                .build();
        assertThat(context.getSingletons()).contains(prices);
        assertThat(context.getSingletons(PriceList.class)).containsExactly(prices);
        assertThat(context.getSingleton(TestConfiguration.class).price).isEqualTo(12);
        var doc = context.openPage("/").getDocument();
        doc.getElementById("pair").click();
        assertThat(orders).containsExactly(new CheckoutPage.Order(2, 24));
        assertThat(doc.getElementById("receipt").getInnerText()).isEqualTo("€24");
    }

    @Test
    void explicitPageAndGeneratedMockWorkWithExcludedPackage() {
        var context = IntegrationTestContext.builder()
                .withBasePackageClass(CheckoutBuilderTest.class)
                .withoutPackage("test.api.shop")
                .withSingleton(CheckoutPage.class)
                .withSingleton(CheckoutPage.Calculator.class)
                .withSingleton(CheckoutPage.Currency.class)
                .withMock(CheckoutPage.Orders.class)
                .build();

        assertThat(context.getOptionalSingleton(MultipleChoicePage.class)).isEmpty();
        var doc = context.openPage(CheckoutPage.class).getDocument();
        var shop = DomAssert.assertAndGetRootElement(doc, "html")
                .assertAndGetChildElements("head", "body").pick("body")
                .assertAndGetChildElement("main").assertId("shop");
        var controls = shop.assertAndGetChildElements("button", "button", "output").assertSize(3);
        controls.pickAll("input").assertEmpty();
        assertThat(controls.pickAll("button").size()).isEqualTo(2);
        assertThatThrownBy(() -> controls.pick("button")).hasMessageContaining("too many");
        controls.pickAll("button").andThen(buttons ->
                assertThat(buttons).extracting(Element::getId).containsExactly("solo", "pair"));
        controls.pick(0).assertTrimmedContent("One seat").getElement().click();
        verify(context.getSingleton(CheckoutPage.Orders.class)).save(new CheckoutPage.Order(1, 25));
        DomAssert.assertChildElements(doc.getElementById("shop"), "button", "button", "output")
                .pickAll("output").toUniqueResult().assertAttribute("aria-live").assertAttribute("aria-live", "polite")
                .assertTextContent("€25").assertNoChildElements()
                .assertAndGetParentElement("main").assertNoChildElement("input");
    }

    @Test
    void tagAssertionChecksTheNameIndependentlyOfChildren() {
        var section = Element.of("<section><span>Ready</span></section>");
        DomAssert.assertNoChildElement(section, "input");
        assertThatThrownBy(() -> DomAssert.assertNoChildElement(section, "span")).hasMessageContaining("span");
        var label = DomAssert.assertAndGetChildElement(section, "span");
        DomAssert.assertTagName(label.getElement(), "span");
        assertThatThrownBy(() -> DomAssert.assertAndGetParentElement(label.getElement(), "div"))
                .hasMessageContaining("div");
        assertThatThrownBy(() -> label.assertTagName("button")).hasMessageContaining("button");
        label.assertAndGetParentElement("section").assertTagName("section").assertChildElements("span");
    }
}
