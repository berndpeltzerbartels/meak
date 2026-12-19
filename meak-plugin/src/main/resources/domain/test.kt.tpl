import dev.meak.boot.test.MeakTest
import dev.meak.context.IntegrationTestContext
import dev.meak.test.Mock
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertNotNull

@MeakTest(@name@sPage::class, @name@ListFrontlet::class, @name@FormFrontlet::class)
class @name@sPageTest {
    @Mock
    lateinit var service: @name@Service

    @Test
    fun opensList(context: IntegrationTestContext) {
        val client = context.openPage("/@table@.html")
        assertNotNull(client.document.getElementById("add"))
    }
}
