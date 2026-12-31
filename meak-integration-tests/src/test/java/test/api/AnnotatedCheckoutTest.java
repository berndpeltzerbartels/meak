package test.api;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.AppContext;
import dev.meak.context.Init;
import dev.meak.context.Inject;
import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestClient;
import dev.meak.context.Value;
import dev.meak.test.Captor;
import dev.meak.test.Mock;
import dev.meak.test.Spy;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import test.api.rates.PriceList;
import test.api.shop.CheckoutPage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@MeakTest(value = CheckoutPage.Currency.class, packages = "test.api.shop", packageClasses = PriceList.class)
class AnnotatedCheckoutTest {
    private IntegrationTestContext context;

    @Mock
    private CheckoutPage.Orders orders;
    @Spy
    private CheckoutPage.Calculator calculator;
    @Captor
    private ArgumentCaptor<CheckoutPage.Order> saved;
    @Inject
    private PriceList prices;
    @Value("receipt.label")
    private String label;

    private String initialPrice;

    @Init
    void initialize() {
        initialPrice = label + " " + prices.price();
    }

    @Test
    void welcomeClientUsesTheSameBeansAsTheTest(IntegrationTestContext injected, AppContext app, TestClient client) {
        assertThat(injected).isSameAs(context);
        assertThat(app).isSameAs(context.getAppContext());
        assertThat(initialPrice).isEqualTo("Order 25");
        assertThat(app.getSingleton(CheckoutPage.class).prices()).isSameAs(prices);

        client.getDocument().getElementById("pair").click();

        verify(calculator).total(2, 25);
        verify(orders).save(saved.capture());
        assertThat(saved.getValue()).isEqualTo(new CheckoutPage.Order(2, 50));
        assertThat(client.getDocument().getElementById("receipt").getInnerText()).isEqualTo("€50");
    }
}
