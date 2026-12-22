package dev.meak.context;

import lombok.extern.slf4j.Slf4j;
import dev.meak.utils.lang.MethodUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * Runtime component that executes methods annotated with {@link Scheduled}.
 * <p>
 * The MEAK context creates this component automatically. Application components can inject it if they need to stop
 * scheduled work explicitly, but normal applications only use {@link Scheduled} on component methods.
 */
@Slf4j
public class Scheduler {

    private final List<ScheduledMethod> methods = new ArrayList<>();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(new SchedulerThreadFactory());
    private boolean started;

    void register(SingletonWrapper singleton, Method method) {
        methods.add(new ScheduledMethod(singleton, method));
    }

    void start() {
        if (started) {
            return;
        }
        started = true;
        for (ScheduledMethod method : methods) {
            method.schedule(executor);
        }
    }

    int registeredMethodCount() {
        return methods.size();
    }

    /**
     * Stops all scheduled invocations and interrupts currently running scheduled work.
     */
    public void shutdown() {
        executor.shutdownNow();
    }

    private static final class ScheduledMethod {
        private final SingletonWrapper singleton;
        private final Method method;
        private final Scheduled scheduled;
        private final CronSchedule cron;

        private ScheduledMethod(SingletonWrapper singleton, Method method) {
            this.singleton = singleton;
            this.method = method;
            this.scheduled = method.getAnnotation(Scheduled.class);
            if (scheduled.cron().isEmpty() && scheduled.at().isEmpty()) {
                cron = null;
                if ((scheduled.fixedRate() > 0) == (scheduled.fixedDelay() > 0)) {
                    throw new IllegalStateException("Scheduled method must define exactly one positive interval, at or cron: " + method);
                }
                if (!scheduled.zone().isEmpty()) {
                    throw new IllegalStateException("A zone requires at or cron: " + method);
                }
            } else {
                if (!scheduled.at().isEmpty() && !scheduled.cron().isEmpty()) {
                    throw new IllegalStateException("Cannot combine at and cron: " + method);
                }
                if (scheduled.fixedRate() != -1 || scheduled.fixedDelay() != -1 || scheduled.initialDelay() != 0) {
                    throw new IllegalStateException("Cannot combine at or cron with an interval or initialDelay: " + method);
                }
                try {
                    cron = scheduled.at().isEmpty()
                            ? new CronSchedule(scheduled.cron(), scheduled.zone())
                            : CronSchedule.at(scheduled.at(), scheduled.zone());
                    cron.nextAfter(Instant.now()); // Reject impossible dates before starting any jobs.
                } catch (IllegalArgumentException | DateTimeException e) {
                    throw new IllegalStateException("Invalid calendar schedule on " + method + ": " + e.getMessage(), e);
                }
            }
        }

        private void schedule(ScheduledExecutorService executor) {
            long initialDelay = Math.max(0, scheduled.initialDelay());
            if (cron != null) {
                scheduleNext(executor);
            } else if (scheduled.fixedRate() > 0) {
                executor.scheduleAtFixedRate(this::invoke, initialDelay, scheduled.fixedRate(), scheduled.timeUnit());
            } else {
                executor.scheduleWithFixedDelay(this::invoke, initialDelay, scheduled.fixedDelay(), scheduled.timeUnit());
            }
        }

        private void scheduleNext(ScheduledExecutorService executor) {
            if (executor.isShutdown()) return;
            Instant now = Instant.now();
            long delay = Duration.between(now, cron.nextAfter(now)).toNanos();
            try {
                executor.schedule(() -> {
                    invoke();
                    scheduleNext(executor);
                }, delay, TimeUnit.NANOSECONDS);
            } catch (RejectedExecutionException e) {
                if (!executor.isShutdown()) throw e;
            }
        }

        private void invoke() {
            try {
                MethodUtils.invoke(singleton.getTarget(), method);
            } catch (InvocationTargetException e) {
                log.error("Scheduled method {} failed", method, e.getTargetException());
            } catch (RuntimeException e) {
                log.error("Scheduled method {} failed", method, e);
            }
        }
    }

    private static final class SchedulerThreadFactory implements ThreadFactory {
        private int counter;

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "meak-scheduler-" + ++counter);
            thread.setDaemon(true);
            return thread;
        }
    }
}
