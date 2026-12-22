package dev.meak.context;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * Marks a no-argument component method for scheduled execution by the MEAK context.
 * <p>
 * Choose one positive interval or a calendar schedule using {@link #at()} or {@link #cron()}.
 * Fixed rate measures the interval between method starts. Fixed delay measures the interval from the end of one
 * invocation to the start of the next.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Scheduled {

    /**
     * Delay before the first invocation, measured in {@link #timeUnit()}.
     */
    long initialDelay() default 0;

    /**
     * Interval between invocation starts. Mutually exclusive with {@link #fixedDelay()}.
     */
    long fixedRate() default -1;

    /**
     * Delay after an invocation completes. Mutually exclusive with {@link #fixedRate()}.
     */
    long fixedDelay() default -1;

    /**
     * Unit used for {@link #initialDelay()}, {@link #fixedRate()}, and {@link #fixedDelay()}.
     */
    TimeUnit timeUnit() default TimeUnit.MILLISECONDS;

    /**
     * Six-field calendar expression with leading seconds, followed by minutes, hours,
     * day of month, month and day of week. For example, {@code 0 0 9 * * MON-FRI}.
     * Cannot be combined with intervals or an initial delay.
     */
    String cron() default "";

    /**
     * Daily time pattern in hour:minute or hour:minute:second order.
     * For example, {@code *:15} runs at fifteen minutes past each hour.
     * Cannot be combined with cron, intervals or an initial delay.
     */
    String at() default "";

    /** Time zone for calendar schedules, for example {@code Europe/Berlin}. Defaults to the JVM zone. */
    String zone() default "";
}
