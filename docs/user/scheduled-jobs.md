# Scheduled Jobs

[Documentation map](../../README.md)

Use `@Scheduled` when a MEAK Boot application needs periodic background work. Typical examples are reminder delivery,
cleanup jobs, polling small external systems, or cache refreshes.

MEAK creates a `Scheduler` component automatically during context startup. After all components are constructed,
dependencies are injected, and initialization methods have run, the scheduler registers and starts all methods annotated
with `@Scheduled`.

```java
import dev.meak.context.Component;
import dev.meak.context.Scheduled;

import java.util.concurrent.TimeUnit;

@Component
class ReminderJob {

    private final ReminderService reminderService;

    ReminderJob(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    void sendDueReminders() {
        reminderService.sendDueReminders();
    }
}
```

Scheduled methods must be parameterless `void` methods. They run on the original component instance, so constructor
injection, field injection, `@Value`, and `@Init` are already available when the first invocation happens.

## Fixed Delay And Fixed Rate

For interval scheduling, choose one of the following options.

- `fixedDelay`: waits after one invocation has finished before starting the next one.
- `fixedRate`: starts invocations at a regular interval measured from start to start.

`initialDelay` delays only the first invocation. Set `timeUnit` explicitly. MEAK 0.4.x requires it.
In the 0.5.0 preview the default for intervals is milliseconds.

```java
import dev.meak.context.Scheduled;
import java.util.concurrent.TimeUnit;

@Scheduled(initialDelay = 5, fixedRate = 10, timeUnit = TimeUnit.SECONDS)
void refreshDashboardCache() {
}
```

If a scheduled invocation throws an exception, MEAK logs the error and keeps the scheduler alive for later invocations.

## Wall-clock schedules

**MEAK Boot 0.5.0-SNAPSHOT preview.** Use `at` for a daily time pattern or `cron` when the date matters.
Both use the same calendar and require no additional library.

```java
import dev.meak.context.Component;
import dev.meak.context.Scheduled;

@Component
class ReportJobs {
    @Scheduled(at = "*:15")
    void hourlySummary() {}

    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Europe/Berlin")
    void weekdayReport() {}
}
```

The `at` pattern uses `hour:minute` or `hour:minute:second` in 24-hour time.
Omitted seconds in `at` default to zero. The `cron` expression always starts with seconds.

| Daily time pattern | Equivalent six-field cron | When it runs |
| --- | --- | --- |
| `09:00` | `0 0 9 * * *` | Daily at 09:00 |
| `*:15` | `0 15 * * * *` | At 15 minutes past each hour |
| `*:*/15` | `0 */15 * * * *` | At minutes 00, 15, 30 and 45 |
| `8-17:05,35` | `0 5,35 8-17 * * *` | Twice per hour from 08:05 through 17:35 |

### Cron fields

In MEAK Boot 0.5.0-SNAPSHOT, `@Scheduled(cron = "...")` requires six fields in this order — second, minute, hour, day of month, month and day of week.
To adapt a five-field Unix schedule, prepend `0` for seconds. For example, `30 0 9 * * MON-FRI`
runs at 09:00:30 from Monday through Friday.

- Use `*` for all values, commas for lists, a hyphen for an inclusive ascending range and `/` for a step.
  Steps restart at the field boundary. In the minute field, `*/40` selects 00 and 40 each hour.
  For a constant 40-minute interval, use `fixedRate` with `TimeUnit.MINUTES`.
- Minutes and seconds range from 0 to 59, hours from 0 to 23, days of the month from 1 to 31,
  months from 1 to 12 or JAN to DEC, and weekdays from 1 (MON) to 7 (SUN). Sunday also accepts 0.
- MEAK requires **both** day fields to match when both are restricted. Some Unix cron implementations
  match either day field. Use `?` or `*` to leave a day field unrestricted.
  Use `L` alone for the last day of the month, as in `0 0 12 L * *` for noon on that day.

### Timing and validation

For `at` and `cron` in MEAK Boot 0.5.0-SNAPSHOT, the default zone is the JVM time zone at context startup. Set `zone` to an ID such as
`Europe/Berlin` or `UTC` for a predictable deployment. MEAK skips local times lost during the
spring clock change and uses only the first occurrence of a repeated local time in autumn.

Use exactly one of `at`, `cron`, `fixedDelay` and `fixedRate`. Calendar schedules reject a nonzero
`initialDelay` and ignore `timeUnit`. A zone requires a calendar schedule. Invalid expressions,
impossible dates and unknown zones fail during context creation. Each calendar job schedules its
next occurrence after the previous invocation finishes. Missed occurrences are skipped.

## Scheduler Component

The scheduler is a normal MEAK context singleton. Applications usually do not need it directly, but it can be injected
when infrastructure code wants to stop scheduled work explicitly.

```java
import dev.meak.context.Inject;
import dev.meak.context.Scheduler;

class ShutdownHook {

    @Inject
    Scheduler scheduler;

    void stop() {
        scheduler.shutdown();
    }
}
```
