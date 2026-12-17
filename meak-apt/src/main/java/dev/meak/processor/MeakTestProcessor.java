package dev.meak.processor;

import com.google.auto.service.AutoService;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Annotation processor that generates test files for @Page controllers.
 * Creates tests using @MeakBootTest and IntegrationTestContext.
 */
@SupportedOptions({"meak.testOutputDir", "meak.testLanguage"})
@AutoService(Processor.class)
public class MeakTestProcessor extends AbstractProcessor {

    /* ---- options ---- */
    private static final String OPT_TEST_OUT = "meak.testOutputDir";
    private static final String OPT_TEST_LANGUAGE = "meak.testLanguage";
    private static final String LANGUAGE_GROOVY = "groovy";

    /* ---- annotations ---- */
    private static final String ANN_PAGE = "dev.meak.Page";

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of(ANN_PAGE);
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annos, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) return false;

        Path outDir = resolveOutDir();
        if (outDir == null) return false;

        generateTests(roundEnv, ANN_PAGE, outDir);

        return false; // allow others
    }

    /* ====================================================================== */
    /*                               Core                                     */
    /* ====================================================================== */

    private void generateTests(RoundEnvironment env, String annoFqcn, Path outRoot) {
        for (TypeElement type : findAnnotatedTypes(env, annoFqcn)) {
            generateTestIfMissing(type, outRoot);
        }
    }

    private void generateTestIfMissing(TypeElement type, Path outRoot) {
        Path target = targetPath(outRoot, type);
        if (Files.exists(target)) return; // never overwrite

        String testContent = isGroovyTestLanguage() ? generateGroovyTestContent(type) : generateJavaTestContent(type);
        writeFile(target, testContent);
    }

    /* ====================================================================== */
    /*                          Test generation                                */
    /* ====================================================================== */

    private String generateJavaTestContent(TypeElement type) {
        String testPackage = processingEnv.getElementUtils()
                .getPackageOf(type)
                .getQualifiedName()
                .toString();

        String typePackage = processingEnv.getElementUtils()
                .getPackageOf(type)
                .getQualifiedName()
                .toString();

        String className = type.getSimpleName().toString();
        String testClassName = className + "Test";

        // Extract page URL from @Page annotation
        Optional<String> pageUrl = findAnnotationStringValue(type, ANN_PAGE, "value");
        String url = pageUrl.orElse("/unknown.html");

        // Check if we need an import for the controller class
        boolean needsImport = !testPackage.equals(typePackage);

        StringBuilder sb = new StringBuilder();

        // Package declaration
        if (!testPackage.isEmpty()) {
            sb.append("package ").append(testPackage).append(";\n\n");
        }

        // Imports
        sb.append("import dev.meak.boot.test.MeakBootTest;\n");
        sb.append("import dev.meak.context.IntegrationTestContext;\n");
        sb.append("import dev.meak.test.InTestContext;\n");
        sb.append("import org.junit.jupiter.api.Test;\n\n");
        sb.append("import static org.junit.jupiter.api.Assertions.assertNotNull;\n");

        // Add controller import if needed
        if (needsImport) {
            sb.append("\nimport ").append(type.getQualifiedName()).append(";\n");
        }

        sb.append("\n");

        sb.append("/**\n");
        sb.append(" * Integration test for ").append(className).append("\n");
        sb.append(" * @generated\n");
        sb.append(" */\n");
        sb.append("@MeakBootTest\n");
        sb.append("class ").append(testClassName).append(" {\n\n");

        sb.append("    private IntegrationTestContext context;\n\n");
        sb.append("    @InTestContext\n");
        sb.append("    private ").append(className).append(" ").append(decapitalize(className)).append(";\n\n");

        sb.append("    @Test\n");
        sb.append("    void test() {\n");
        sb.append("        // Edit url if you need path variables or query parameters\n");
        sb.append("        var client = context.openPage(\"").append(url).append("\");\n\n");
        sb.append("        assertNotNull(client.getDocument());\n");
        sb.append("        // TODO: Add more assertions\n");
        sb.append("    }\n");

        sb.append("}\n");

        return sb.toString();
    }

    private String generateGroovyTestContent(TypeElement type) {
        String testPackage = processingEnv.getElementUtils()
                .getPackageOf(type)
                .getQualifiedName()
                .toString();

        String typePackage = processingEnv.getElementUtils()
                .getPackageOf(type)
                .getQualifiedName()
                .toString();

        String className = type.getSimpleName().toString();
        String testClassName = className + "Test";
        String url = findAnnotationStringValue(type, ANN_PAGE, "value").orElse("/unknown.html");
        boolean needsImport = !testPackage.equals(typePackage);

        StringBuilder sb = new StringBuilder();

        if (!testPackage.isEmpty()) {
            sb.append("package ").append(testPackage).append("\n\n");
        }

        sb.append("import dev.meak.boot.test.MeakBootTest\n");
        sb.append("import dev.meak.context.IntegrationTestContext\n");
        sb.append("import dev.meak.test.InTestContext\n");
        sb.append("import org.junit.jupiter.api.Test\n\n");
        sb.append("import static org.junit.jupiter.api.Assertions.assertNotNull\n");
        if (needsImport) {
            sb.append("\nimport ").append(type.getQualifiedName()).append("\n");
        }
        sb.append("\n");

        sb.append("/**\n");
        sb.append(" * Integration test for ").append(className).append("\n");
        sb.append(" * @generated\n");
        sb.append(" */\n");
        sb.append("@MeakBootTest\n");
        sb.append("class ").append(testClassName).append(" {\n\n");

        sb.append("    private IntegrationTestContext context\n\n");
        sb.append("    @InTestContext\n");
        sb.append("    private ").append(className).append(" ").append(decapitalize(className)).append("\n\n");

        sb.append("    @Test\n");
        sb.append("    void test() {\n");
        sb.append("        // Edit url if you need path variables or query parameters\n");
        sb.append("        def client = context.openPage('").append(url).append("')\n\n");
        sb.append("        assertNotNull(client.document)\n");
        sb.append("        // TODO: Add more assertions\n");
        sb.append("    }\n");

        sb.append("}\n");

        return sb.toString();
    }

    private String decapitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (value.length() > 1 && Character.isUpperCase(value.charAt(0)) && Character.isUpperCase(value.charAt(1))) {
            return value;
        }
        return Character.toLowerCase(value.charAt(0)) + value.substring(1);
    }

    /* ====================================================================== */
    /*                          Annotation reading                             */
    /* ====================================================================== */

    /**
     * Reads the String value from an annotation element.
     */
    private Optional<String> findAnnotationStringValue(TypeElement type, String annotationFqcn, String elementName) {
        for (var mirror : type.getAnnotationMirrors()) {
            var annType = mirror.getAnnotationType();
            var annElement = (TypeElement) annType.asElement();
            if (!annElement.getQualifiedName().contentEquals(annotationFqcn)) continue;

            // Map of explicitly set values:
            var values = mirror.getElementValues();

            // Find the method slot:
            for (var method : annElement.getEnclosedElements()) {
                if (method.getKind() != ElementKind.METHOD) continue;
                var exec = (ExecutableElement) method;
                if (!exec.getSimpleName().contentEquals(elementName)) continue;

                // explicitly set value?
                var explicit = values.get(exec);
                if (explicit != null) {
                    Object v = explicit.getValue();
                    return Optional.ofNullable(v).map(Object::toString);
                }
                // Default value (if exists)
                var def = exec.getDefaultValue();
                if (def != null) {
                    Object v = def.getValue();
                    return Optional.ofNullable(v).map(Object::toString);
                }
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /* ====================================================================== */
    /*                                IO & paths                               */
    /* ====================================================================== */

    private Path targetPath(Path outRoot, TypeElement type) {
        String pkg = processingEnv.getElementUtils()
                .getPackageOf(type)
                .getQualifiedName()
                .toString();

        String testFile = type.getSimpleName() + "Test." + testFileExtension();
        Path base = pkg.isEmpty() ? outRoot : outRoot.resolve(pkg.replace('.', '/'));
        return base.resolve(testFile);
    }

    private void writeFile(Path target, String content) {
        try {
            Files.createDirectories(target.getParent());
            Files.writeString(target, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (IOException ignored) {
            // silent by design
        }
    }

    private Path resolveOutDir() {
        String val = processingEnv.getOptions().get(OPT_TEST_OUT);
        return (val == null || val.isBlank()) ? null : Paths.get(val);
    }

    private String testFileExtension() {
        return isGroovyTestLanguage() ? "groovy" : "java";
    }

    private boolean isGroovyTestLanguage() {
        return LANGUAGE_GROOVY.equalsIgnoreCase(processingEnv.getOptions().get(OPT_TEST_LANGUAGE));
    }

    /* ====================================================================== */
    /*                           Utilities                                     */
    /* ====================================================================== */

    private Set<TypeElement> findAnnotatedTypes(RoundEnvironment env, String annotationFqcn) {
        TypeElement ann = processingEnv.getElementUtils().getTypeElement(annotationFqcn);
        if (ann == null) return Collections.emptySet();

        Set<TypeElement> result = new LinkedHashSet<>();
        for (Element e : env.getElementsAnnotatedWith(ann)) {
            if (e.getKind() == ElementKind.CLASS) {
                result.add((TypeElement) e);
            }
        }
        return result;
    }
}
