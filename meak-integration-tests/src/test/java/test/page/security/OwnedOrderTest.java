package test.page.security;

import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OwnedOrderTest {
    private static UserAccountImpl account(String id) {
        var user = new UserAccountImpl();
        user.setUserId(id);
        return user;
    }

    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withLoggedInUser(account("alice"))
            .withSingleton(OwnedOrderPage.class)
            .withSingleton(OwnedOrderPage.OrderGuard.class)
            .withSingleton(OwnedOrderPage.InvoiceGuard.class)
            .build();
    private final OwnedOrderPage page = context.getSingleton(OwnedOrderPage.class);

    private int submit(String action, String binding, String data) {
        var request = """
                {"clientId":"orders","pageId":"/owned-order.html","pageUrl":"/owned-order.html",
                 "zoneId":"UTC","action":"%s","formBinding":"%s","formData":{"%s":%s}}
                """.formatted(action, binding, binding, data);
        return context.invokeBackend("POST", "/meak/form/action", Map.of(), request).getStatus();
    }

    @Test
    void parameterGuardChecksTheSubmittedIdBeforeCallingTheAction() {
        var client = context.openPage("/owned-order.html");
        client.getDocument().getElementById("save").click();
        assertThat(page.saves).isOne();

        client.getDocument().getInputElementById("order-id").setValue("43");
        client.getDocument().getElementById("save").click();
        assertThat(page.saves).isOne();
        assertThat(client.getWindow().location.href).contains("/login.html?redirect_uri=", "owned-order.html");
    }

    @Test
    void sameOrderIsDeniedToAnotherUserAndToGuestsInTheSameContext() {
        for (var user : new UserAccountImpl[]{account("bob"), null}) {
            var client = context.createClient(user);
            client.openPage("/owned-order.html");
            client.getDocument().getElementById("save").click();
            assertThat(page.saves).isZero();
            assertThat(client.getWindow().location.href).contains("/login.html?redirect_uri=", "owned-order.html");
        }
    }

    @Test
    void ownershipIsCheckedAgainAfterATransfer() {
        String order = "{\"id\":42}";
        assertThat(submit("save", "order", order)).isEqualTo(200);
        assertThat(page.saves).isOne();
        context.getSingleton(OwnedOrderPage.OrderGuard.class).owners.put(42L, "bob");
        assertThat(submit("save", "order", order)).isEqualTo(401);
        assertThat(page.saves).isOne();
    }

    @Test
    void bothTheInvoiceTypeAndItsNestedRecordComponentMustPass() {
        assertThat(submit("invoice", "invoice", "{\"id\":7,\"order\":{\"id\":42}}")).isEqualTo(200);
        assertThat(page.saves).isOne();
        assertThat(submit("invoice", "invoice", "{\"id\":8,\"order\":{\"id\":42}}")).isEqualTo(401);
        assertThat(submit("invoice", "invoice", "{\"id\":7,\"order\":{\"id\":43}}")).isEqualTo(401);
        assertThat(page.saves).isOne();
    }

    @Test
    void nestedFieldOfAMutableFormAlsoRequiresOwnership() {
        assertThat(submit("ship", "shipment", "{\"order\":{\"id\":42}}")).isEqualTo(200);
        assertThat(page.saves).isOne();
        assertThat(submit("ship", "shipment", "{\"order\":{\"id\":43}}")).isEqualTo(401);
        assertThat(page.saves).isOne();
    }
}
