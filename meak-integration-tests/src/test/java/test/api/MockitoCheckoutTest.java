package test.api;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.TestClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.Spy;
import test.api.rates.PriceList;
import test.api.shop.CheckoutPage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

abstract class CheckoutDoubles {
    @Mock
    CheckoutPage.Orders orders;
    @Spy
    CheckoutPage.Calculator calculator;
    @Captor
    ArgumentCaptor<CheckoutPage.Order> saved;
}

@MeakTest({CheckoutPage.class, CheckoutPage.Currency.class, PriceList.class})
class MockitoCheckoutTest extends CheckoutDoubles {
    @Test
    void recognizesInheritedMockitoFieldsWithoutMockitoExtension(TestClient client) {
        client.getDocument().getElementById("solo").click();
        verify(calculator).total(1, 25);
        verify(orders).save(saved.capture());
        assertThat(saved.getValue()).isEqualTo(new CheckoutPage.Order(1, 25));
    }
}
