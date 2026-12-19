package dev.meak.boot.test;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Enables the MEAK JUnit Jupiter integration test context for a test class.
 *
 * <p>The extension starts a small MEAK test context, scans the configured packages, and supports the field annotations
 * from {@code dev.meak.test} such as {@code @Mock}, {@code @Spy}, {@code @Captor}. Use this
 * annotation for page/frontlet integration tests and for component tests that should run with MEAK dependency injection
 * instead of manually wiring every dependency.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@ExtendWith(MeakTestExtension.class)
public @interface MeakTest {

    /** Application classes to register. Only explicitly specified packages are scanned. */
    Class<?>[] value() default {};

    /**
     * Package names to scan for MEAK components used by the test context.
     */
    String[] packages() default {};

    /**
     * Classes whose packages should be scanned for MEAK components.
     */
    Class<?>[] packageClasses() default {};
}
