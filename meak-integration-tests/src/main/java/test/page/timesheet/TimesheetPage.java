package test.page.timesheet;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;
import java.util.List;

@Page("/timesheet.html")
class TimesheetPage {
    private final Timesheet sheet;

    TimesheetPage(Timesheet sheet) {
        this.sheet = sheet;
    }

    @FormData("entry")
    Timesheet.Entry entry() {
        return sheet.today();
    }

    @ModelData("entries")
    List<Timesheet.Entry> entries() {
        return sheet.entries();
    }

    @ModelData("total")
    int total() {
        return sheet.totalHours();
    }

    @Action("save")
    void save(@FormData("entry") Timesheet.Entry entry) {
        sheet.save(entry);
    }

    @Action("standardDay")
    @FormData("entry")
    Timesheet.Entry standardDay(@FormData("entry") Timesheet.Entry entry) {
        return new Timesheet.Entry(entry.ticket(), 8);
    }
}
