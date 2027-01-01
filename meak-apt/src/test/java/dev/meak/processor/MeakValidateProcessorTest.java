package dev.meak.processor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class MeakValidateProcessorTest {

    @TempDir
    Path tempDir;

    @Test
    void rejectsServerOnlyFormAndModelPaths() throws IOException {
        var template = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(template.getParent());
        Files.writeString(template, """
                <html><body>
                <form m:binding="account">
                  <input m:binding="token"/>
                  <input m:binding="detail.pin"/>
                  <input m:binding="name"/>
                </form>
                <m:form binding="account"><m:input binding="token"/></m:form>
                <p>${profile.detail.pin}</p>
                </body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.*;
                @Page("/probe.html") class ProbePage {
                    record Detail(@ServerOnly String pin) {}
                    record Account(String name, @ServerOnly String token, Detail detail) {}
                    @FormData("account") Account account() { return null; }
                    @ModelData("profile") Account profile() { return null; }
                }
                """, "-Ameak.allErrors=true");
        assertThat(errorMessages(diagnostics)).hasSize(3)
                .allSatisfy(error -> assertThat(error).contains("@ServerOnly"))
                .anySatisfy(error -> assertThat(error).contains("token"))
                .anySatisfy(error -> assertThat(error).contains("detail.pin"));
    }

    @Test
    void rejectsFrontletAndModalOnSameClass() throws IOException {
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                @dev.meak.Frontlet(id = "list")
                @dev.meak.Modal(id = "dialog")
                class ProbePage {}
                """);
        assertThat(errorMessages(diagnostics)).singleElement().asString()
                .contains("example.ProbePage", "already uses frontlet rendering", "Remove @Frontlet and keep @Modal.");
    }

    @Test
    void failsFastByDefault() throws IOException {
        writeInvalidTemplate();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageWithProcessor(false);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("src/main/java/example/ProbePage.html:5")
                .contains("m:error-class requires m:binding or m:error-binding");
    }

    @Test
    void canReportAllErrors() throws IOException {
        writeInvalidTemplate();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageWithProcessor(false, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(2);
        assertThat(errors.get(0)).contains("m:error-class requires m:binding or m:error-binding");
        assertThat(errors.get(1)).contains("Template binds \"customer\", but no @ModelData or @FormData");
    }

    @Test
    void acceptsBindingAwareTemplateAttributes() throws IOException {
        writeValidTemplate();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, validPageSource());

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void acceptsFrameworkFormBindingAsFormDataUsage() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <m:form binding="contact">
                      <m:input binding="description"/>
                    </m:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    static class ContactForm {
                        String description;
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void acceptsThemeStandardFieldsAsFormAndModelDataUsage() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <xt:form binding="contact" action="saveContact">
                      <xt:input binding="description" title="Description"/>
                      <xt:select binding="stage" title="Stage" options="stages"/>
                      <xt:textarea binding="notes" title="Notes"/>
                      <xt:checkbox binding="newsletter" title="Newsletter"/>
                      <xt:radio binding="preferredContact" title="Preferred contact" options="contactTypes" option-value="code" option-label="label"/>
                    </xt:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    @ModelData("stages")
                    List<String> stages() {
                        return List.of();
                    }

                    @ModelData("contactTypes")
                    List<String> contactTypes() {
                        return List.of();
                    }

                    static class ContactForm {
                        String description;
                        String stage;
                        String notes;
                        boolean newsletter;
                        String preferredContact;
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void acceptsThemeFormPageAsFormDataUsage() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <xt:form-page title="Contact" binding="contact" action="saveContact">
                      <xt:input binding="description" title="Description"/>
                    </xt:form-page>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    static class ContactForm {
                        String description;
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void requiresThemeFieldTitles() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <xt:form binding="contact">
                      <xt:input binding="description"/>
                      <xt:select binding="stage" options="stages"/>
                      <xt:textarea binding="notes"/>
                      <xt:checkbox binding="newsletter"/>
                      <xt:radio binding="preferredContact" options="contactTypes"/>
                    </xt:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    @ModelData("stages")
                    List<String> stages() {
                        return List.of();
                    }

                    @ModelData("contactTypes")
                    List<String> contactTypes() {
                        return List.of();
                    }

                    static class ContactForm {
                        String description;
                        String stage;
                        String notes;
                        boolean newsletter;
                        String preferredContact;
                    }
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(5);
        assertThat(errors.get(0)).contains("ProbePage.html:5").contains("xt:input requires title.");
        assertThat(errors.get(1)).contains("ProbePage.html:6").contains("xt:select requires title.");
        assertThat(errors.get(2)).contains("ProbePage.html:7").contains("xt:textarea requires title.");
        assertThat(errors.get(3)).contains("ProbePage.html:8").contains("xt:checkbox requires title.");
        assertThat(errors.get(4)).contains("ProbePage.html:9").contains("xt:radio requires title.");
    }

    @Test
    void validatesThemeGridAndFieldSpans() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <xt:form binding="contact">
                      <xt:grid columns="1">
                        <xt:input binding="description" title="Description" span="0"/>
                        <xt:select binding="stage" title="Stage" options="stages" span="12"/>
                        <xt:textarea binding="notes" title="Notes" span="0"/>
                        <xt:checkbox binding="newsletter" title="Newsletter" span="12"/>
                        <xt:radio binding="preferredContact" title="Preferred contact" options="contactTypes" span="0"/>
                      </xt:grid>
                    </xt:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    @ModelData("stages")
                    List<String> stages() {
                        return List.of();
                    }

                    @ModelData("contactTypes")
                    List<String> contactTypes() {
                        return List.of();
                    }

                    static class ContactForm {
                        String description;
                        String stage;
                        String notes;
                        boolean newsletter;
                        String preferredContact;
                    }
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(6);
        assertThat(errors.get(0)).contains("ProbePage.html:5").contains("xt:grid columns must be a number between 2 and 11.");
        assertThat(errors.get(1)).contains("ProbePage.html:6").contains("xt:input span must be a number between 1 and 11.");
        assertThat(errors.get(2)).contains("ProbePage.html:7").contains("xt:select span must be a number between 1 and 11.");
        assertThat(errors.get(3)).contains("ProbePage.html:8").contains("xt:textarea span must be a number between 1 and 11.");
        assertThat(errors.get(4)).contains("ProbePage.html:9").contains("xt:checkbox span must be a number between 1 and 11.");
        assertThat(errors.get(5)).contains("ProbePage.html:10").contains("xt:radio span must be a number between 1 and 11.");
    }

    @Test
    void acceptsMixedThemeAndRegularFormFields() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <form m:binding="contact">
                      <input m:binding="description"/>
                      <xt:input binding="email" title="E-mail"/>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    static class ContactForm {
                        String description;
                        String email;
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void acceptsSharedValueParameterWithProviderMethod() throws IOException {
        writeTemplateUsingName();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;
                import dev.meak.SharedValue;

                @Page("/probe.html")
                class ProbePage {
                    @SharedValue("customer")
                    Customer customer() {
                        return new Customer();
                    }

                    @ModelData("name")
                    String name(@SharedValue("customer") Customer customer) {
                        return customer.name;
                    }

                    static class Customer {
                        String name;
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void rejectsSharedValueParameterWithoutProviderMethod() throws IOException {
        writeTemplateUsingName();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;
                import dev.meak.SharedValue;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("name")
                    String name(@SharedValue("customer") Customer customer) {
                        return customer.name;
                    }

                    static class Customer {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("@SharedValue parameter \"customer\"")
                .contains("has no matching @SharedValue method");
    }

    @Test
    void rejectsActionSharedValueProviderMethod() throws IOException {
        writeTemplateUsingName();

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.Action;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import dev.meak.SharedValue;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    @SharedValue("customer")
                    Customer customer() {
                        return new Customer();
                    }

                    @ModelData("name")
                    String name(@SharedValue("customer") Customer customer) {
                        return customer.name;
                    }

                    static class Customer {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("@SharedValue methods must not be annotated with @Action");
    }

    @Test
    void validatesThemeFormFieldBindingsAgainstFormObject() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <xt:form binding="contact">
                      <xt:input binding="missing" title="Missing"/>
                    </xt:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("contact")
                    ContactForm contact() {
                        return new ContactForm();
                    }

                    static class ContactForm {
                        String description;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("ProbePage.html:5")
                .contains("Template binds field \"missing\" on @FormData \"contact\"");
    }

    @Test
    void validatesFormFieldBindingsAgainstFormObject() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <form m:binding="customer">
                      <input m:binding="name"/>
                      <input m:binding="missing"/>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer")
                    CustomerForm customer() {
                        return new CustomerForm();
                    }

                    static class CustomerForm {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("ProbePage.html:6")
                .contains("Template binds field \"missing\" on @FormData \"customer\"");
    }

    @Test
    void doesNotUseFormDataAsTemplateExpressionRoot() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <m:form binding="customer">
                      <m:input binding="name"/>
                    </m:form>
                    <p>${customer.name}</p>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer")
                    CustomerForm customer() {
                        return new CustomerForm();
                    }

                    static class CustomerForm {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("Template uses \"customer\"")
                .contains("no @ModelData");
    }

    @Test
    void acceptsPrivateFieldsWithAccessorsAsFormFields() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <m:form binding="customer">
                      <m:input binding="firstName"/>
                      <m:checkbox binding="active"/>
                    </m:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer")
                    CustomerForm customer() {
                        return new CustomerForm();
                    }

                    static class CustomerForm {
                        private String firstName;
                        private boolean active;
                        String getFirstName() {
                            return "";
                        }

                        boolean isActive() {
                            return true;
                        }
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void groovyStubsExposeGeneratedPropertiesButNotComputedOrInternalGetters() throws IOException {
        Path page = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(page.getParent());
        Files.writeString(page, """
                <html><body><div m:repeat="item:items">
                  ${item.id} ${item.code} ${item.description} ${item.metaClass}
                </div></body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;
                @Page("/probe.html")
                class ProbePage {
                    @ModelData("items") List<Item> items() { return List.of(); }
                    abstract static class Item implements groovy.lang.GroovyObject {
                        public String getCode() { return null; }
                        public void setCode(String value) {}
                        @groovy.transform.Generated public Long getId() { return null; }
                        public String getDescription() { return ""; }
                        @groovy.transform.Generated @groovy.transform.Internal
                        public groovy.lang.MetaClass getMetaClass() { return null; }
                    }
                }
                """, "-Ameak.allErrors=true");
        assertThat(String.join(" ", errorMessages(diagnostics)))
                .contains("item.description", "item.metaClass").doesNotContain("item.id", "item.code");
    }

    @Test
    void rejectsComputedPropertiesOnRepeatedModelItems() throws IOException {
        Path page = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(page.getParent());
        Files.writeString(page, """
                <html><body><div m:repeat="sq:squares">
                  <span m:if="sq.hasPiece" class="${sq.pieceClass}">${sq.glyph}</span>
                </div></body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;
                @Page("/probe.html")
                class ProbePage {
                    @ModelData("squares") List<Square> squares() { return List.of(); }
                    static class Square {
                        private String glyph;
                        public String getPieceClass() { return "white"; }
                        public boolean isHasPiece() { return true; }
                    }
                }
                """, "-Ameak.allErrors=true");
        assertThat(String.join(" ", errorMessages(diagnostics)))
                .contains("sq.pieceClass", "sq.hasPiece", "computed getter").doesNotContain("sq.glyph");
    }

    @Test
    void rejectsGetterAndSetterWithoutFormField() throws IOException {
        Path page = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(page.getParent());
        Files.writeString(page, """
                <html><body><m:form binding="customer"><m:input binding="value"/></m:form></body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.FormData;
                import dev.meak.Page;
                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer") CustomerForm customer() { return new CustomerForm(); }
                    static class CustomerForm {
                        public String getValue() { return ""; }
                        public void setValue(String value) {}
                    }
                }
                """);
        assertThat(String.join(" ", errorMessages(diagnostics))).contains("value", "getter");
    }

    @Test
    void acceptsRecordComponentsAsFormFields() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <m:form binding="customer">
                      <m:input binding="name"/>
                    </m:form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer")
                    CustomerForm customer() {
                        return new CustomerForm("");
                    }

                    record CustomerForm(String name) {
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void validatesIterationExpressionsAgainstModelData() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <ul m:foreach="customer:${customers}">
                      <li>${customer.firstName}</li>
                    </ul>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customers")
                    Object customers() {
                        return new Object();
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void validatesModelDataPropertyPaths() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <p>${customer.address.city}</p>
                    <p>${customer.address.IHMehl}</p>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customer")
                    Customer customer() {
                        return new Customer();
                    }

                    static class Customer {
                        Address address;
                    }

                    static class Address {
                        String city;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("Template uses property \"IHMehl\"")
                .contains("customer.address.IHMehl");
    }

    @Test
    void validatesRepeatVariablePropertyPaths() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <article m:repeat="customer:customers">
                      <strong>${customer.name}</strong>
                      <span>${customer.IHMehl}</span>
                    </article>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;
                import java.util.List;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customers")
                    List<Customer> customers() {
                        return List.of();
                    }

                    static class Customer {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("Template uses property \"IHMehl\"")
                .contains("customer.IHMehl");
    }

    @Test
    void validatesInheritedModelDataProperties() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <p>${customer.inheritedName}</p>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customer")
                    Customer customer() {
                        return new Customer();
                    }

                    static class BaseCustomer {
                        String inheritedName;
                    }

                    static class Customer extends BaseCustomer {
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void validatesRepeatExpressionsAgainstModelData() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <article m:repeat="customer:customers" class="${customer.active ? 'active' : ''}">
                      <strong>${customer.name}</strong>
                    </article>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customers")
                    Object customers() {
                        return new Object();
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void rejectsComplexActionParameterValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.Action;
                import dev.meak.Page;
                import dev.meak.ActionParameter;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@ActionParameter("step") StepId step) {
                    }

                    static class StepId {
                        String value;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).contains("@ActionParameter supports only simple values");
    }

    @Test
    void allowsSimpleActionParameterValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import java.math.BigDecimal;
                import java.time.LocalDate;
                import dev.meak.Action;
                import dev.meak.Page;
                import dev.meak.ActionParameter;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@ActionParameter("id") long id,
                                @ActionParameter("name") String name,
                                @ActionParameter("amount") BigDecimal amount,
                                @ActionParameter("date") LocalDate date,
                                @ActionParameter("stage") Stage stage) {
                    }

                    enum Stage {
                        TODO
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void allowsUnnamedActionParameterValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.Action;
                import dev.meak.ActionParameter;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@ActionParameter String id) {
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void allowsIndexedActionParameterValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import dev.meak.Action;
                import dev.meak.ActionParameter;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@ActionParameter(index = 1) String from,
                                @ActionParameter(index = 2) String to) {
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void allowsUnnamedFrontletParameterMapWithSimpleValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(true, """
                package example;

                import java.util.Map;
                import dev.meak.Action;
                import dev.meak.Page;
                import dev.meak.FrontletParameter;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@FrontletParameter Map<String, Integer> parameters) {
                    }
                }
                """);

        assertThat(errorMessages(diagnostics)).isEmpty();
    }

    @Test
    void rejectsUnnamedFrontletParameterMapWithoutStringKeys() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import java.util.Map;
                import dev.meak.Action;
                import dev.meak.Page;
                import dev.meak.FrontletParameter;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@FrontletParameter Map<Integer, String> parameters) {
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).contains("@FrontletParameter maps must use String keys.");
    }

    @Test
    void rejectsUnnamedFrontletParameterMapWithComplexValues() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <button m:action="select">Select</button>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import java.util.Map;
                import dev.meak.Action;
                import dev.meak.Page;
                import dev.meak.FrontletParameter;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    void select(@FrontletParameter Map<String, StepId> parameters) {
                    }

                    static class StepId {
                        String value;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).contains("@FrontletParameter maps support only simple value types.");
    }

    @Test
    void rejectsLoadAttributeOnActionFormDataReturnValue() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <form m:binding="step">
                      <input m:binding="name">
                      <button m:action="select">Select</button>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.Action;
                import dev.meak.FormData;
                import dev.meak.ModelDataLoad;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @Action
                    @FormData(value = "step", load = ModelDataLoad.INITIAL)
                    StepForm select() {
                        return new StepForm();
                    }

                    static class StepForm {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).contains("@FormData load is only supported on form initialization methods");
    }

    @Test
    void rejectsFormDataParameterOutsideActionMethod() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>${name}</body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.FormData;
                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("name")
                    String name(@FormData("step") StepForm form) {
                        return form.name;
                    }

                    static class StepForm {
                        String name;
                    }
                }
                """);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).contains("@FormData parameters are only supported on @Action methods.");
    }

    @Test
    void reportsTemplateDataErrorsAtTheElementLine() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <head>
                    <link rel="stylesheet" href="/probe.css"/>
                  </head>
                  <body>
                    <li>${missing.name}</li>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageWithProcessor(false);

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0))
                .contains("ProbePage.html:7")
                .contains("Template uses \"missing\"");
    }

    @Test
    void reportsUnusedModelDataAndMissingExpressionRoot() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <p>${customer.firstName}</p>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("unused")
                    Object unused() {
                        return new Object();
                    }
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).hasSize(2);
        assertThat(errors.get(0)).contains("@ModelData \"unused\" is not used");
        assertThat(errors.get(1)).contains("Template uses \"customer\"");
        assertThat(errors).noneMatch(error -> error.contains("firstName"));
    }

    @Test
    void rejectsTemplateDataNotDeclaredByModelOrFormDataMethods() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <p>${dynamicModel.name}</p>
                    <form m:binding="dynamicForm">
                      <input m:binding="description"/>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.Action;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @Action("save")
                    void save() {
                    }

                    static class Customer {
                        String name;
                    }

                    static class CustomerForm {
                        String description;
                    }
                }
                """, "-Ameak.allErrors=true");

        var errors = errorMessages(diagnostics);
        assertThat(errors).anyMatch(error -> error.contains("dynamicModel"));
        assertThat(errors).anyMatch(error -> error.contains("dynamicForm"));
    }

    @Test
    void validatesDragDropAndSelectionRules() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <div m:selection-class="selected">Standalone</div>
                    <span m:drag="piece">${piece}</span>
                    <div m:drop="move">Drop</div>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("piece")
                    Object piece() {
                        return new Object();
                    }
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).anyMatch(error -> error.contains("m:selection-class requires a surrounding element"));
        assertThat(errors).anyMatch(error -> error.contains("m:drag must use name:expression syntax"));
        assertThat(errors).anyMatch(error -> error.contains("m:drop must use actionName(arg1, arg2) syntax"));
    }

    @Test
    void validatesHandlerAndNormalizerBackedAttributes() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <div m:repeat="items"></div>
                    <ul m:foreach="items"></ul>
                    <a m:page="">Broken page link</a>
                    <button m:action="">Broken action</button>
                    <m:a>Broken framework link</m:a>
                    <m:button>Broken framework button</m:button>
                    <m:parameter>Missing name</m:parameter>
                    <section m:storage-binding="unknown">
                      <span>${customer.name}</span>
                    </section>
                    <m:form>
                      <m:input binding="name"/>
                      <m:message/>
                    </m:form>
                    <main m:default-frontlet="DetailsFrontlet"></main>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customer")
                    Object customer() {
                        return new Object();
                    }
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).anyMatch(error -> error.contains("m:page requires a page URL or page id"));
        assertThat(errors).anyMatch(error -> error.contains("m:action requires an action name"));
        assertThat(errors).anyMatch(error -> error.contains("m:a requires page, frontlet, or modal"));
        assertThat(errors).anyMatch(error -> error.contains("m:button requires page, frontlet, modal, or action"));
        assertThat(errors).anyMatch(error -> error.contains("m:parameter requires name"));
        assertThat(errors).anyMatch(error -> error.contains("m:storage-binding must be one of localStorage, sessionStorage, or clientState"));
        assertThat(errors).anyMatch(error -> error.contains("m:form requires binding. Use <m:form binding=\"customer\">"));
        assertThat(errors).anyMatch(error -> error.contains("m:repeat=\"item:items\""));
        assertThat(errors).anyMatch(error -> error.contains("m:foreach=\"item:items\""));
        assertThat(errors).anyMatch(error -> error.contains("m:message requires message-for"));
        assertThat(errors).anyMatch(error -> error.contains("m:default-frontlet requires m:frontlet-container"));
    }

    @Test
    void rejectsUnknownFrameworkElements() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <m:foreach var="customer" array="customers">
                      <m:unknown name="customer-card"/>
                    </m:foreach>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);

        DiagnosticCollector<JavaFileObject> diagnostics = compilePageSourceWithProcessor(false, """
                package example;

                import java.util.List;
                import dev.meak.ModelData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @ModelData("customers")
                    List<Customer> customers() {
                        return List.of(new Customer("Ada"));
                    }
                }

                record Customer(String name) {
                }
                """, "-Ameak.allErrors=true");

        List<String> errors = errorMessages(diagnostics);
        assertThat(errors).anyMatch(error -> error.contains("Unknown MEAK element <m:unknown>"));
    }

    @Test
    void globalMessagesOnlyUseTheEnclosingBoundForm() throws IOException {
        Path template = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(template.getParent());
        Files.writeString(template, """
                <html xmlns:m="https://meak.dev/xsd"><body>
                    <m:form binding="customer"><div><m:global-messages/></div></m:form>
                    <form m:binding="customer"><m:global-messages/></form>
                    <main><m:global-messages/></main>
                    <form><m:global-messages/></form>
                </body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.Page;
                import dev.meak.FormData;
                @Page("/probe.html") class ProbePage {
                    @FormData("customer") Customer customer() { return new Customer(); }
                }
                class Customer {}
                """, "-Ameak.allErrors=true");
        assertThat(errorMessages(diagnostics)).hasSize(2).allSatisfy(message ->
                assertThat(message).contains("ProbePage.html", "<m:global-messages/>", "<m:form binding=", "<form m:binding="));
    }

    @Test
    void rejectsUnknownFrameworkAttributesOnHtmlAndMeakElements() throws IOException {
        Path template = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(template.getParent());
        Files.writeString(template, """
                <html xmlns:m="https://meak.dev/xsd"><body>
                    <button id="remove" data-confirm="yes" aria-label="Remove" m:confirm="Really?">Delete</button>
                    <m:if condition="true" m:iff="true">Text</m:if>
                </body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.Page;
                @Page("/probe.html") class ProbePage {}
                """, "-Ameak.allErrors=true");
        assertThat(errorMessages(diagnostics)).hasSize(2)
                .anyMatch(error -> error.contains("Unknown MEAK attribute m:confirm on <button>"))
                .anyMatch(error -> error.contains("Unknown MEAK attribute m:iff on <m:if>"));
    }

    @Test
    void acceptsOnchangeActionOnFormsOnly() throws IOException {
        Path template = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(template.getParent());
        Files.writeString(template, """
                <html xmlns:m="https://meak.dev/xsd"><body>
                    <form m:binding="customer" m:onchange-action="save">
                        <select m:binding="country" m:onchange-action="save"></select>
                    </form>
                    <m:form binding="customer" onchange-action="save"></m:form>
                </body></html>
                """);
        var diagnostics = compilePageSourceWithProcessor(false, """
                package example;
                import dev.meak.Action;
                import dev.meak.FormData;
                import dev.meak.Page;
                @Page("/probe.html") class ProbePage {
                    @FormData("customer") Customer customer() { return new Customer(); }
                    @Action("save") void save(@FormData("customer") Customer customer) {}
                }
                class Customer { public String country; }
                """, "-Ameak.allErrors=true");
        assertThat(errorMessages(diagnostics)).hasSize(1)
                .allMatch(error -> error.contains("m:onchange-action is only supported on <form>."));
    }

    private void writeInvalidTemplate() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <form m:binding="customer">
                      <label m:error-class="error">Name</label>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);
    }

    private void writeValidTemplate() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>
                    <form m:binding="customer">
                      <input m:binding="price"/>
                      <label m:error-binding="name" m:error-class="error">Name</label>
                    </form>
                  </body>
                </html>
                """, StandardCharsets.UTF_8);
    }

    private void writeTemplateUsingName() throws IOException {
        Path templateFile = tempDir.resolve("src/main/java/example/ProbePage.html");
        Files.createDirectories(templateFile.getParent());
        Files.writeString(templateFile, """
                <!DOCTYPE html>
                <html>
                  <body>${name}</body>
                </html>
                """, StandardCharsets.UTF_8);
    }

    private DiagnosticCollector<JavaFileObject> compilePageWithProcessor(boolean expectedSuccess, String... additionalOptions) throws IOException {
        return compilePageSourceWithProcessor(expectedSuccess, defaultPageSource(), additionalOptions);
    }

    private DiagnosticCollector<JavaFileObject> compilePageSourceWithProcessor(boolean expectedSuccess,
                                                                              String source,
                                                                              String... additionalOptions) throws IOException {
        Path sourceFile = tempDir.resolve("src/main/java/example/ProbePage.java");
        Files.createDirectories(sourceFile.getParent());
        Files.writeString(sourceFile, source, StandardCharsets.UTF_8);

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertThat(compiler).as("Tests must run on a JDK, not a JRE").isNotNull();

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> compilationUnits = fileManager.getJavaFileObjects(sourceFile);
            List<String> options = compilerOptions(additionalOptions);
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, options, null, compilationUnits);
            task.setProcessors(List.of(new MeakValidateProcessor()));

            Boolean success = task.call();
            assertThat(success).isEqualTo(expectedSuccess);
        }
        return diagnostics;
    }

    private String defaultPageSource() {
        return """
                package example;

                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                }
                """;
    }

    private String validPageSource() {
        return """
                package example;

                import dev.meak.FormData;
                import dev.meak.Page;

                @Page("/probe.html")
                class ProbePage {
                    @FormData("customer")
                    CustomerForm customer() {
                        return new CustomerForm();
                    }

                    static class CustomerForm {
                        String price;
                        String name;
                    }
                }
                """;
    }

    private List<String> compilerOptions(String... additionalOptions) {
        List<String> options = new ArrayList<>();
        options.add("-proc:only");
        options.add("-classpath");
        options.add(System.getProperty("java.class.path"));
        options.add("-Ameak.projectDir=" + tempDir.toAbsolutePath());
        options.addAll(List.of(additionalOptions));
        return options;
    }

    private List<String> errorMessages(DiagnosticCollector<JavaFileObject> diagnostics) {
        List<String> errors = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                errors.add(diagnostic.getMessage(Locale.ROOT));
            }
        }
        return errors;
    }
}
