package dev.meak.context;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CronScheduleTest {
    private static void check(String expression, String zone, String now, String expected) {
        var schedule = new CronSchedule(expression, zone);
        assertEquals(Instant.parse(expected), schedule.nextAfter(Instant.parse(now)), expression);
    }

    @Test
    void clockPatternsUseHourMinuteSecondOrder() {
        Instant now = Instant.parse("2026-01-01T10:15:00Z");
        assertEquals(Instant.parse("2026-01-01T11:15:00Z"), CronSchedule.at("*:15", "UTC").nextAfter(now));
        assertEquals(Instant.parse("2026-01-01T10:30:00Z"), CronSchedule.at("*:*/15", "UTC").nextAfter(now));
        assertEquals(Instant.parse("2026-01-01T10:15:30Z"), CronSchedule.at("10:15:30", "UTC").nextAfter(now));
        assertEquals(Instant.parse("2026-01-02T08:00:00Z"), CronSchedule.at("09:00", "Europe/Berlin").nextAfter(now));
        for (String invalid : new String[]{"24:00", "*:60", "12:", "00:00:", "12", "9 0:00", "1:2:3:4"}) {
            assertThrows(IllegalArgumentException.class, () -> CronSchedule.at(invalid, "UTC"), invalid);
        }
    }

    @Test
    void namedAndNumericWeekdaysSkipWeekends() {
        for (String expression : new String[]{"0 0 9 * * MON-FRI", "0 0 9 ? * 1-5"}) {
            check(expression, "Europe/Berlin", "2026-01-02T08:00:00Z", "2026-01-05T08:00:00Z");
        }
    }

    @Test
    void secondsStepsRangesAndLists() {
        check("*/15 0,30 8-10 * * *", "UTC", "2026-01-01T08:00:14.999Z", "2026-01-01T08:00:15Z");
        check("*/15 0,30 8-10 * * *", "UTC", "2026-01-01T08:00:45Z", "2026-01-01T08:30:00Z");
        check("0 */5 * * * *", "UTC", "2026-12-31T23:59:59Z", "2027-01-01T00:00:00Z");
        check("0 0 0 1-7 * 0", "UTC", "2026-01-04T00:00:00Z", "2026-02-01T00:00:00Z");
    }

    @Test
    void monthEndsAndLeapYears() {
        check("0 0 12 L * ?", "UTC", "2028-02-01T00:00:00Z", "2028-02-29T12:00:00Z");
        check("0 0 12 29 feb *", "UTC", "2096-03-01T00:00:00Z", "2104-02-29T12:00:00Z");
        check("0 0 12 31 * *", "UTC", "2026-04-01T00:00:00Z", "2026-05-31T12:00:00Z");
    }

    @Test
    void skipsMissingLocalTimeAndRunsRepeatedTimeOnlyOnce() {
        check("0 30 2 * * *", "Europe/Berlin", "2026-03-28T12:00:00Z", "2026-03-30T00:30:00Z");
        check("0 30 2 * * *", "Europe/Berlin", "2026-10-24T12:00:00Z", "2026-10-25T00:30:00Z");
        check("0 30 2 * * *", "Europe/Berlin", "2026-10-25T00:30:00Z", "2026-10-26T01:30:00Z");
        check("0 30 2 * * *", "Europe/Berlin", "2026-10-25T01:00:00Z", "2026-10-26T01:30:00Z");
    }

    @Test
    void rejectsMalformedFieldsAndImpossibleDates() {
        for (String expr : new String[]{"* *", "0 60 * * * *", "0 * 24 * * *", "0 */0 * * * *",
                "0 0 0 31 FEB *", "0 0 0 * * FRI-MON", "0 0 0 * * 8", "0 0, 0 * * *", "* * * * * * *"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new CronSchedule(expr, "UTC").nextAfter(Instant.EPOCH), expr);
        }
    }
}
