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
 * The value is persisted as the stable change-set id. Use {@link #previous()} to
 * chain change sets in execution order. Each independent chain can start
 * without a predecessor. Change-set ids are global, change ids are local to the set.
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

    Class<?> previous() default None.class;

    final class None {
        private None() {
        }
    }
}
