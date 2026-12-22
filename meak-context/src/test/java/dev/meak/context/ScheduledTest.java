package dev.meak.context;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ScheduledTest {

    @Test
    void fixedDelayMethodIsRegisteredAndRepeats() throws InterruptedException {
        InvokedComponent.latch = new CountDownLatch(2);

        AppContext context = AppContext.builder()
                .withSingletonClass(InvokedComponent.class)
                .build();
        Scheduler scheduler = context.getSingleton(Scheduler.class);

        try {
            assertEquals(1, scheduler.registeredMethodCount());
            assertTrue(InvokedComponent.latch.await(1, TimeUnit.SECONDS));
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void schedulerIsAvailableAsContextSingleton() {
        AppContext context = AppContext.builder()
                .withSingletonClass(SchedulerConsumer.class)
                .build();
        Scheduler scheduler = context.getSingleton(Scheduler.class);
        SchedulerConsumer consumer = context.getSingleton(SchedulerConsumer.class);

        try {
            assertSame(scheduler, consumer.scheduler);
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void fixedRateMethodRepeatsWithExplicitTimeUnit() throws InterruptedException {
        TimeUnitComponent.latch = new CountDownLatch(2);

        AppContext context = AppContext.builder()
                .withSingletonClass(TimeUnitComponent.class)
                .build();
        Scheduler scheduler = context.getSingleton(Scheduler.class);

        try {
            assertTrue(TimeUnitComponent.latch.await(1, TimeUnit.SECONDS));
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void scheduledMethodMustDefineExactlyOneInterval() {
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> AppContext.builder()
                .withSingletonClass(MissingIntervalComponent.class)
                .build());

        assertTrue(exception.getMessage().contains("exactly one positive interval"));
    }

    @Test
    void scheduledMethodMustNotHaveParameters() {
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> AppContext.builder()
                .withSingletonClass(ParameterComponent.class)
                .build());

        assertTrue(exception.getMessage().contains("must not have parameters"));
    }

    @Test
    void cronRepeatsAfterAnInvocationFails() throws InterruptedException {
        CronComponent.latch = new CountDownLatch(2);
        var context = AppContext.builder().withSingletonClass(CronComponent.class).build();
        var scheduler = context.getSingleton(Scheduler.class);
        try {
            assertTrue(CronComponent.latch.await(5, TimeUnit.SECONDS));
        } finally {
            scheduler.shutdown();
        }
    }

    @Test
    void invalidSchedulesFailDuringContextCreation() {
        for (Class<?> type : new Class<?>[]{MixedSchedule.class, MixedCalendar.class, InvalidDate.class, InvalidZone.class, IntervalZone.class}) {
            var error = assertThrows(IllegalStateException.class,
                    () -> AppContext.builder().withSingletonClass(type).build());
            assertTrue(error.getMessage().contains(type.getSimpleName()), error::getMessage);
        }
    }

    static class CronComponent {
        static CountDownLatch latch;

        @Scheduled(cron = "* * * * * *", zone = "UTC")
        void tick() {
            latch.countDown();
            if (latch.getCount() == 1) throw new IllegalStateException("First invocation fails intentionally");
        }
    }

    @Test
    void fiveFieldCronFailsAtStartup() {
        var error = assertThrows(IllegalStateException.class,
                () -> AppContext.builder().withSingletonClass(FiveFieldCron.class).build());
        assertTrue(error.getMessage().contains("six fields"), error::getMessage);
    }

    static class FiveFieldCron {
        @Scheduled(cron = "0 9 * * MON-FRI")
        void tick() {}
    }

    static class MixedSchedule {
        @Scheduled(cron = "0 0 9 * * *", fixedRate = 10)
        void tick() {}
    }

    static class MixedCalendar {
        @Scheduled(at = "*:15", cron = "0 0 9 * * *")
        void tick() {}
    }

    static class InvalidDate {
        @Scheduled(cron = "0 0 9 31 FEB *")
        void tick() {}
    }

    static class InvalidZone {
        @Scheduled(cron = "0 0 9 * * *", zone = "Unknown/Zone")
        void tick() {}
    }

    static class IntervalZone {
        @Scheduled(fixedRate = 10, zone = "UTC")
        void tick() {}
    }

    static class InvokedComponent {
        static CountDownLatch latch;

        @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MILLISECONDS)
        void tick() {
            latch.countDown();
        }
    }

    static class SchedulerConsumer {
        @Inject
        Scheduler scheduler;
    }

    static class TimeUnitComponent {
        static CountDownLatch latch;

        @Scheduled(initialDelay = 1, fixedRate = 10, timeUnit = TimeUnit.MILLISECONDS)
        void tick() {
            latch.countDown();
        }
    }

    static class MissingIntervalComponent {
        @Scheduled(timeUnit = TimeUnit.MILLISECONDS)
        void tick() {
        }
    }

    static class ParameterComponent {
        @Scheduled(fixedDelay = 100, timeUnit = TimeUnit.MILLISECONDS)
        void tick(String value) {
        }
    }
}
