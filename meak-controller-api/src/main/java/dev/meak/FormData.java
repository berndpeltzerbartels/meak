package dev.meak;

import java.lang.annotation.*;

/**
 * Binds a Java object to a form in the associated HTML page or frontlet.
 *
 * <p>Every serialized property reaches the browser, even if the template
 * never uses it. Mark private data with {@link ServerOnly} or return a DTO
 * containing only the properties the user may see.</p>
 *
 * <p>When used on a method, the non-null return value is used to pre-fill the form.
 * When used on a method parameter, the submitted form data is injected into
 * the argument. This is a snapshot of the submitted values. Changing the
 * argument alone does not save it.</p>
 *
 * <p>To save and stay here, use a {@code void} action. MEAK normally calls
 * the form provider again. To display an unsaved draft instead, return a form
 * from an {@link Action} annotated with {@code @FormData} for the same key.</p>
 *
 * <p>Example:</p>
 *
 * <pre>{@code
 * @FormData("product")
 * Product initForm() {
 *     return service.currentProduct();
 * }
 *
 * @Action("save")
 * void save(@FormData("product") Product product) {
 *     service.save(product);
 * }
 * }</pre>
 * <p>
 * If the value of the annotation is empty, the model will be accessible under the method name.
 * If the method is a getter (e.g. {@code getUser()}), the model will be accessible under the property name.
 */
@Documented
@Target({ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface FormData {

    String value();

    /**
     * Defines in which controller lifecycle phase this form value is loaded.
     *
     * <p>This attribute is only evaluated when {@code @FormData} is used on a
     * method to initialize a form. Action parameters annotated with
     * {@code @FormData} always receive submitted form values.</p>
     */
    ModelDataLoad load() default ModelDataLoad.ALWAYS;
}
