package test.page.timesheet;

import dev.meak.context.Component;
import dev.meak.validation.Mandatory;
import java.util.List;

// One shared, in-memory demo sheet. Use a user-scoped repository for personal data.
@Component
class Timesheet {
    public record Entry(@Mandatory String ticket, int hours) {}

    private volatile Entry today = new Entry("Support", 6);

    Entry today() {
        return today;
    }

    List<Entry> entries() {
        return List.of(new Entry("Planning", 2), today);
    }

    int totalHours() {
        return entries().stream().mapToInt(Entry::hours).sum();
    }

    void save(Entry entry) {
        today = new Entry(entry.ticket().strip(), entry.hours());
    }
}
