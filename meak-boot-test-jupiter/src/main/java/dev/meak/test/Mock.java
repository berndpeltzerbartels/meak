package dev.meak.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Creates a Mockito mock, registers it in the MEAK test context, and injects it into the annotated test field.
 *
 * <p>Supplies a missing dependency or replaces one matching bean. Multiple matching beans are ambiguous.
 * Mock a concrete implementation to preserve other collection members. A factory with a broader declared
 * return type can run before the actual type is known.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Mock {
}
