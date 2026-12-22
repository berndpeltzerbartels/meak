package test.page.timesheet;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimesheetPageTest {
    private final IntegrationTestContext context = IntegrationTestContext.builder()
            .withBasePackageClass(TimesheetPage.class).build();

    @Test
    void saveRefreshesFormListAndTotalWithoutNavigation() {
        var doc = context.openPage("/timesheet.html").getDocument();
        assertEquals("8", doc.getElementById("total").getInnerText());
        doc.getInputElementById("ticket").setValue("  Review  ");
        doc.getInputElementById("hours").setValue("7");
        doc.getElementById("save").click();

        assertEquals("Review", doc.getInputElementById("ticket").getValue());
        assertTrue(doc.getElementById("entries").getInnerText().contains("Review"));
        assertEquals("9", doc.getElementById("total").getInnerText());
        var reopened = context.openPage("/timesheet.html").getDocument();
        assertEquals("7", reopened.getInputElementById("hours").getValue());
    }

    @Test
    void fillingInHoursOnlyChangesTheDraft() {
        var doc = context.openPage("/timesheet.html").getDocument();
        doc.getInputElementById("ticket").setValue("Review");
        doc.getElementById("standard").click();

        assertEquals("Review", doc.getInputElementById("ticket").getValue());
        assertEquals("8", doc.getInputElementById("hours").getValue());
        assertEquals("8", doc.getElementById("total").getInnerText());
        var reopened = context.openPage("/timesheet.html").getDocument();
        assertEquals("Support", reopened.getInputElementById("ticket").getValue());
        assertEquals("6", reopened.getInputElementById("hours").getValue());
    }

    @Test
    void rejectedSaveLeavesTheFormOpenForCorrection() {
        var doc = context.openPage("/timesheet.html").getDocument();
        doc.getInputElementById("ticket").setValue("");
        doc.getInputElementById("hours").setValue("7");
        doc.getElementById("save").click();
        assertEquals("8", doc.getElementById("total").getInnerText());
        assertEquals("7", doc.getInputElementById("hours").getValue());
        doc.getInputElementById("ticket").setValue("Review");
        doc.getElementById("save").click();
        assertEquals("9", doc.getElementById("total").getInnerText());
    }
}
