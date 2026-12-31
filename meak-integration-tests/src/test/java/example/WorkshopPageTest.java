package example;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkshopPageTest {

    @Test
    void welcomePageUpdatesTheQuoteForEachSeatSelection() {
        var context = IntegrationTestContext.builder().withSingleton(WorkshopPage.class).build();
        var client = context.openPage("/");

        assertThat(client.getDocument().getElementById("total").getInnerText()).isEqualTo("Choose your seats");

        client.getDocument().getElementById("solo").click();
        assertThat(client.getDocument().getElementById("total").getInnerText()).isEqualTo("Total €25");

        client.getDocument().getElementById("team").click();
        assertThat(client.getDocument().getElementById("total").getInnerText()).isEqualTo("Total €80");

        client.getDocument().getElementById("pair").click();
        assertThat(client.getDocument().getElementById("total").getInnerText()).isEqualTo("Total €50");
    }

    @Test
    void visitorsHaveIndependentQuotesOnTheSamePage() {
        var context = IntegrationTestContext.builder().withSingleton(WorkshopPage.class).build();
        var first = context.openPage("/workshop.html");
        first.getDocument().getElementById("team").click();

        var second = context.openPage("/workshop.html");
        assertThat(second.getDocument().getElementById("total").getInnerText()).isEqualTo("Choose your seats");
        second.getDocument().getElementById("pair").click();

        assertThat(second.getDocument().getElementById("total").getInnerText()).isEqualTo("Total €50");
        assertThat(first.getDocument().getElementById("total").getInnerText()).isEqualTo("Total €80");
    }
}
