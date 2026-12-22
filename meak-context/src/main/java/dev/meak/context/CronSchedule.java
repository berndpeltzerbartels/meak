package dev.meak.context;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.BitSet;
import java.util.List;
import java.util.Locale;

/** Calendar schedule with second resolution. All fields must match the local time. */
final class CronSchedule {
    private static final List<String> MONTHS = List.of("JAN", "FEB", "MAR", "APR", "MAY", "JUN",
            "JUL", "AUG", "SEP", "OCT", "NOV", "DEC");
    private static final List<String> DAYS = List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");

    private final ZoneId zone;
    private final BitSet seconds, minutes, hours, monthDays, months, weekDays;
    private final boolean lastDay;

    static CronSchedule at(String pattern, String zoneName) {
        String[] time = pattern.strip().split(":", -1);
        if (time.length < 2 || time.length > 3 || !pattern.strip().matches("[0-9*/,:-]+")) {
            throw new IllegalArgumentException("Expected hour:minute or hour:minute:second");
        }
        String second = time.length == 3 ? time[2] : "0";
        if (second.isEmpty() || time[1].isEmpty() || time[0].isEmpty()) throw invalid(pattern);
        return new CronSchedule(second + " " + time[1] + " " + time[0] + " * * *", zoneName);
    }

    CronSchedule(String expression, String zoneName) {
        zone = zoneName.isEmpty() ? ZoneId.systemDefault() : ZoneId.of(zoneName);
        String[] parts = expression.strip().toUpperCase(Locale.ROOT).split("\\s+");
        if (parts.length != 5 && parts.length != 6) {
            throw new IllegalArgumentException("Expected [second] minute hour day-of-month month day-of-week");
        }
        int i = 0;
        seconds = field(parts.length == 6 ? parts[i++] : "0", 0, 59, List.of());
        minutes = field(parts[i++], 0, 59, List.of());
        hours = field(parts[i++], 0, 23, List.of());
        String day = parts[i++];
        lastDay = day.equals("L");
        monthDays = field(lastDay || day.equals("?") ? "*" : day, 1, 31, List.of());
        months = field(parts[i++], 1, 12, MONTHS);
        weekDays = field(parts[i].equals("?") ? "*" : parts[i], 0, 7, DAYS);
        if (weekDays.get(0)) weekDays.set(7);
    }

    private static BitSet field(String text, int min, int max, List<String> names) {
        BitSet values = new BitSet();
        for (String item : text.split(",", -1)) {
            String[] stepParts = item.split("/", -1);
            String[] range = stepParts[0].split("-", -1);
            if (stepParts.length > 2 || range.length > 2) throw invalid(text);
            int step = stepParts.length == 2 ? number(stepParts[1], List.of()) : 1;
            boolean wildcard = stepParts[0].equals("*");
            int first = wildcard ? min : number(range[0], names);
            int last = range.length == 2 ? number(range[1], names) :
                    wildcard || stepParts.length == 2 ? max : first;
            if (first < min || last > max || first > last || step < 1 || step > max - min + 1) {
                throw invalid(text);
            }
            for (int n = first; n <= last; n += step) values.set(n);
        }
        return values;
    }

    private static int number(String value, List<String> names) {
        int index = names.indexOf(value);
        if (index >= 0) return index + 1;
        if (!value.matches("[0-9]+")) throw invalid(value);
        return Integer.parseInt(value);
    }

    private static IllegalArgumentException invalid(String field) {
        return new IllegalArgumentException("Invalid cron field '" + field + "'");
    }

    Instant nextAfter(Instant now) {
        var local = now.atZone(zone);
        LocalDate today = local.toLocalDate();
        // Gregorian dates and weekdays repeat after 400 years. Bound impossible schedules.
        LocalDate limit = today.plusYears(400);
        for (LocalDate day = today; !day.isAfter(limit); day = day.plusDays(1)) {
            if (!months.get(day.getMonthValue()) || !monthDays.get(day.getDayOfMonth())
                    || !weekDays.get(day.getDayOfWeek().getValue())
                    || (lastDay && day.getDayOfMonth() != day.lengthOfMonth())) continue;
            LocalTime start = day.equals(today) ? local.toLocalTime() : LocalTime.MIDNIGHT;
            Instant next = nextOn(day, start, now);
            if (next != null) return next;
        }
        throw new IllegalArgumentException("Cron expression has no matching calendar date");
    }

    private Instant nextOn(LocalDate day, LocalTime start, Instant now) {
        for (int h = hours.nextSetBit(start.getHour()); h >= 0; h = hours.nextSetBit(h + 1)) {
            int firstMinute = h == start.getHour() ? start.getMinute() : 0;
            for (int m = minutes.nextSetBit(firstMinute); m >= 0; m = minutes.nextSetBit(m + 1)) {
                int firstSecond = h == start.getHour() && m == start.getMinute() ? start.getSecond() : 0;
                for (int s = seconds.nextSetBit(firstSecond); s >= 0; s = seconds.nextSetBit(s + 1)) {
                    var candidate = day.atTime(h, m, s);
                    var offsets = zone.getRules().getValidOffsets(candidate);
                    // Skip nonexistent times and run repeated wall-clock times only once.
                    if (offsets.isEmpty()) continue;
                    Instant instant = candidate.toInstant(offsets.get(0));
                    if (instant.isAfter(now)) return instant;
                }
            }
        }
        return null;
    }
}
