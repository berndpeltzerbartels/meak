package dev.meak;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects a value submitted by the action element that triggered the current action.
 *
 * <p>Use this annotation for values passed by {@code m:action} query strings,
 * child {@code <m:parameter>} tags inside action links or buttons, drag and
 * drop action arguments, and form submitter parameters.</p>
 *
 * <p>The parameter belongs to this invocation only. To display the value,
 * explicitly expose it with {@link ModelData}. A matching parameter name
 * never suppresses a model refresh.</p>
 *
 * <p>Set {@link #value()} for a named action parameter. For positional action
 * arguments, either leave the annotation unnamed and let MEAK assign the
 * expression argument position, or set {@link #index()} explicitly. Explicit
 * positional indexes are 1-based and mainly useful for function-style template
 * expressions such as drag-and-drop action arguments.</p>
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface ActionParameter {
    String value() default "";

    /**
     * Explicit 1-based positional action argument index.
     */
    int index() default -1;
}
