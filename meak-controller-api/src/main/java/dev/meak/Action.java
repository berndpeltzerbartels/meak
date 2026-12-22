package dev.meak;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller method as callable from a template action.
 *
 * <p>An action can be triggered by an action link, an action button, or a form
 * submit. Parameters can come from the current page URL, query string, form
 * data, or child {@code <m:parameter>} elements.</p>
 *
 * <p>Use {@code void} by default to stay on this page or frontlet. Save changes
 * through the service that the controller reads. After success, MEAK normally
 * calls its {@link ModelData} and {@link FormData} providers again. To show an
 * unsaved draft, annotate the action with {@link FormData} and return the form.
 * Use a navigation result to change the destination.</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Action {
    String value() default "";

    String[] updateEventKeys() default {};
}
