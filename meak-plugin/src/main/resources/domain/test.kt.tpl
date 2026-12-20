import dev.meak.boot.test.MeakTest
import dev.meak.context.IntegrationTestContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull

@MeakTest(@name@sPage::class, @name@ListFrontlet::class, @name@FormFrontlet::class, @name@sPageTest.MemoryService::class)
class @name@sPageTest {
    @Test
    fun createsEditsAndDeletes(context: IntegrationTestContext) {
        val doc = context.openPage("/@table@.html").document
        doc.getElementById("add").click()
@invalid@
@fill@
        doc.getElementById("save").click()
        doc.getElementById("edit-1").click()
@check@
@edit@
        doc.getElementById("save").click()
        doc.getElementById("edit-1").click()
@changed@
        doc.getElementById("cancel").click()
        doc.getElementById("delete-1").click()
        assertNull(doc.getElementById("edit-1"))
        assertNotNull(doc.getElementById("add"))
    }

    // Exercise the real UI and mapper with one row and no external database.
    class MemoryService : @name@Service {
        private val mapper = @name@Mapper()
        private var row: @name@@entity@? = null

        override fun all() = listOfNotNull(row?.let { mapper.toModel(it) })

        override fun form(id: @id@): @name@Form {
            assertEquals(if (row == null) @createId@ else @rowId@, id)
            return row?.let { mapper.toForm(it) } ?: @name@Form()
        }

        override fun save(id: @id@, form: @name@Form) {
            assertEquals(if (row == null) @createId@ else @rowId@, id)
            row = @name@@entity@().also {
                it.id = @rowId@
                mapper.update(form, it)
            }
        }

        override fun delete(id: @id@) {
            assertEquals(@rowId@, id)
            row = null
        }
    }
}
