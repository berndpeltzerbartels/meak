package dev.meak.ddl;

import jakarta.inject.Qualifier;
import jakarta.inject.Singleton;
import dev.meak.ImportInstances;
import dev.meak.context.Component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Defines a named set of DDL changes.
 * <p>
 * The value is the stable, application-wide change-set ID. Use
 * {@code @ChangeSet(value = "orders", dependsOn = {"customers", "products"})}
 * to run all pending changes in both prerequisites before the orders changes.
 * Multiple sets may depend on the same ID. Among ready sets the smallest ID runs first.
 * Within each set, changes run in alphabetical order of their local {@link Change} IDs.
 * Previously recorded changes are never rerun when dependencies change.
 * <p>
 * This annotation is also a MEAK and Spring component stereotype, so change-set
 * classes do not need an additional component annotation.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Qualifier
@Singleton
@org.springframework.stereotype.Component
@Component
@ImportInstances
public @interface ChangeSet {
    String value();

    /** IDs of required change sets. Missing IDs and cycles fail before any DDL runs. */
    String[] dependsOn() default {};
}
