package dev.meak.boot;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;

/**
 * Marks the entry point of a standalone MEAK Boot application.
 * <p>
 * The main purpose of this annotation is build-time generation for the MEAK
 * Gradle plugin's {@code meakJar} task. The MEAK annotation processor uses
 * the annotated class to generate {@code dev.meak.boot.Runner}, which becomes
 * the executable jar's {@code Main-Class} and delegates to
 * {@link MeakBootRunner}.
 */
@Target(TYPE)
@Retention(RetentionPolicy.SOURCE)
public @interface MeakBootApplication {
}
