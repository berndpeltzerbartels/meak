import dev.meak.boot.test.MeakTest;
import dev.meak.context.IntegrationTestContext;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@MeakTest({@name@sPage.class, @name@ListFrontlet.class, @name@FormFrontlet.class, @name@sPageTest.MemoryService.class})
class @name@sPageTest {
    @Test
    void createsEditsAndDeletes(IntegrationTestContext context) {
        var doc = context.openPage("/@table@.html").getDocument();
        doc.getElementById("add").click();
@invalid@
@fill@
        doc.getElementById("save").click();
        doc.getElementById("edit-1").click();
@check@
@edit@
        doc.getElementById("save").click();
        doc.getElementById("edit-1").click();
@changed@
        doc.getElementById("cancel").click();
        doc.getElementById("delete-1").click();
        assertNull(doc.getElementById("edit-1"));
        assertNotNull(doc.getElementById("add"));
    }

    // Exercise the real UI and mapper with one row and no external database.
    public static class MemoryService implements @name@Service {
        private final @name@Mapper mapper = new @name@Mapper();
        private @name@@entity@ row;

        public List<@name@> all() {
            return row == null ? List.of() : List.of(mapper.toModel(row));
        }

        public @name@Form form(@id@ id) {
            assertEquals(row == null ? @createId@ : @rowId@, id);
            return row == null ? new @name@Form() : mapper.toForm(row);
        }

        public void save(@id@ id, @name@Form form) {
            assertEquals(row == null ? @createId@ : @rowId@, id);
            row = new @name@@entity@();
            row.id = @rowId@;
            mapper.update(form, row);
        }

        public void delete(@id@ id) {
            assertEquals(@rowId@, id);
            row = null;
        }
    }
}
