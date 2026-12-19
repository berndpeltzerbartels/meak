import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.Mock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@MeakTest({@name@sPage.class, @name@ListFrontlet.class, @name@FormFrontlet.class})
class @name@sPageTest {
    @Mock
    private @name@Service service;

    @Test
    void opensList(IntegrationTestContext context) {
        var client = context.openPage("/@table@.html");
        assertNotNull(client.getDocument().getElementById("add"));
    }
}
