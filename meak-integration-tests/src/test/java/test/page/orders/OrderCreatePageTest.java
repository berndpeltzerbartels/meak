package test.page.orders;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Backs the how-to "Navigate to another page after an action" in docs/user/howtos.md. */
class OrderCreatePageTest {
    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withBasePackageClass(OrderCreatePage.class).build();

    @Test
    void createOpensTheDetailPageOfTheNewOrder() {
        var client = context.openPage("/orders/new.html");
        var doc = client.getDocument();
        doc.getInputElementById("customer").setValue("Ada");
        doc.getElementById("create").click();

        assertEquals("Order details", doc.getElementByTagName("title").getInnerText());
        // The heading reads the {id} path variable that PageResponse.of(..., "id", id) filled in.
        assertEquals("Order 1", doc.getElementById("order-heading").getInnerText());
    }

    @Test
    void rejectedCreateStaysOnTheFormWithItsMessage() {
        var client = context.openPage("/orders/new.html");
        var doc = client.getDocument();
        doc.getInputElementById("customer").setValue("");
        doc.getElementById("create").click();

        assertEquals("New order", doc.getElementByTagName("title").getInnerText());
        assertFalse(doc.getElementById("customer-message").getInnerText().isBlank());
        assertEquals(0, context.getSingleton(Orders.class).count());
    }
}
