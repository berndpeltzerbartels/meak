package dev.meak;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Keeps a field or record component out of MEAK's JSON output and rejects
 * attempts to submit it through MEAK forms or typed HTTP request bodies.
 * <pre>{@code
 * record Account(String name, @ServerOnly String passwordHash) {}
 * }</pre>
 * A submitted DTO is a new object. Load protected values from trusted server
 * state before saving. This annotation cannot protect values copied into a
 * different property, a map entry, a string or a custom serializer.
 *
 * @see ModelData
 * @see FormData
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
public @interface ServerOnly {
}
