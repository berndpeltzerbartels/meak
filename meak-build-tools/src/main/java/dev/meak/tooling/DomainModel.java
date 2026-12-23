package dev.meak.tooling;

import javax.lang.model.SourceVersion;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

record DomainModel(String name, String pkg, Language language, boolean spring, boolean mongo,
                   Construction construction, List<Field> fields) {
    enum Construction { GENERATED, CONSTRUCTOR, SETTERS, FIELDS }
    boolean existing() { return construction != Construction.GENERATED; }
    private record ModelFields(Construction construction, List<Field> fields) {}

    enum Language {
        JAVA("java"), GROOVY("groovy"), KOTLIN("kt");
        final String extension;
        Language(String extension) { this.extension = extension; }
        String dir() { return name().toLowerCase(Locale.ROOT); }
    }

    record Field(String name, String type) {
        String label() { return Character.toUpperCase(name.charAt(0)) + name.substring(1); }
        String sql() {
            return switch (type) {
                case "Long" -> "bigint()";
                case "Integer" -> "integer()";
                case "LocalDate" -> "date()";
                case "Boolean" -> "bool()";
                default -> "varchar(254)";
            };
        }
        String column() { return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT); }
        String input() {
            return switch (type) {
                case "Long", "Integer" -> "number";
                case "LocalDate" -> "date";
                case "Boolean" -> "checkbox";
                default -> name.equalsIgnoreCase("email") ? "email" : "text";
            };
        }
    }

    String key() { return name.toLowerCase(Locale.ROOT); }
    String table() { return key() + "s"; }
    String folder() { return pkg.replace('.', '/') + "/"; }
    String id() { return mongo ? "String" : "Long"; }

    private record Source(String pkg, Language lang, Path file) {}
    private record Application(Source source, boolean spring) {}
    private static final Pattern PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)");
    private static final Pattern ENTRY = Pattern.compile("@(?:dev\\.meak\\.boot\\.|org\\.springframework\\.boot\\.autoconfigure\\.)?(MeakBootApplication|SpringBootApplication)\\b");
    private static final Pattern NON_CODE = Pattern.compile("(?s)/\\*.*?\\*/|//[^\\n]*|\"\"\".*?\"\"\"|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'");
    private static final Set<String> RESERVED = Set.of("class", "interface", "object", "when", "val", "var",
            "fun", "is", "in", "as", "def", "trait", "package", "it", "metaClass", "this", "super");

    static DomainModel detect(Path root, String name, Set<String> modules, Set<File> cp) throws IOException {
        String key = name.toLowerCase(Locale.ROOT);
        if (!name.matches("[A-Z][A-Za-z0-9]*") || SourceVersion.isKeyword(key) || RESERVED.contains(key))
            throw new IllegalArgumentException("Use a singular type name, e.g. Customer.");
        if (Set.of("String", "Long", "Integer", "Boolean", "Int", "LocalDate", "List", "Entity", "Repository",
                "Page", "Frontlet", "Action", "Component", "FormData", "ModelData", "Test").contains(name))
            throw new IllegalArgumentException("Choose a domain name that does not collide with generated imports: " + name);
        var apps = new ArrayList<Application>();
        var candidates = new ArrayList<Source>();
        var modelType = Pattern.compile("\\b(?:class|record)\\s+" + name + "\\b");
        for (var lang : Language.values()) {
            var dir = root.resolve("src/main/" + lang.dir());
            if (!Files.isDirectory(dir)) continue;
            try (var paths = Files.walk(dir)) {
                for (var path : paths.filter(p -> p.toString().endsWith("." + lang.extension)).toList()) {
                    String source = NON_CODE.matcher(Files.readString(path)).replaceAll(" ");
                    var pkg = PACKAGE.matcher(source);
                    var unit = new Source(pkg.find() ? pkg.group(1) : "", lang, path);
                    var entry = ENTRY.matcher(source);
                    while (entry.find()) apps.add(new Application(unit, entry.group(1).equals("SpringBootApplication")));
                    if (modelType.matcher(source).find()) candidates.add(unit);
                }
            }
        }
        if (apps.size() != 1 || apps.get(0).source.pkg.isBlank())
            throw new IllegalArgumentException("Expected one @MeakBootApplication or @SpringBootApplication in a named package. Run in the application module. Found: " + apps);
        var app = apps.get(0);
        boolean spring = modules.contains("meak-spring");
        boolean boot = modules.contains("meak-boot") || modules.contains("meak-boot-native");
        if (spring == boot || spring != app.spring)
            throw new IllegalArgumentException("Match the application annotation to exactly one runtime: meak-spring, meak-boot or meak-boot-native.");
        boolean mongo = modules.contains("meak-mongodb");
        boolean sql = modules.stream().anyMatch(Set.of("meak-sql", "meak-h2", "meak-postgresql",
                "meak-mysql", "meak-mariadb", "meak-sqlserver", "meak-oracle",
                "meak-local-credentials-sql", "meak-idp-credentials-sql")::contains);
        if (sql == mongo)
            throw new IllegalArgumentException("Choose one persistence family: a MEAK SQL module (e.g. dev.meak:meak-postgresql or dev.meak:meak-sql) or dev.meak:meak-mongodb.");
        String pkg = app.source.pkg + "." + key;
        if (!SourceVersion.isName(pkg)) throw new IllegalArgumentException("Invalid package " + pkg);
        if (candidates.size() > 1 || (!candidates.isEmpty() && !candidates.get(0).pkg.equals(pkg)))
            throw new IllegalArgumentException("Place a single " + name + " model in " + pkg + " or choose another name. Found: " + candidates);
        var lang = candidates.isEmpty() ? app.source.lang : candidates.get(0).lang;
        if (lang == Language.GROOVY && modules.contains("meak-boot-native"))
            throw new IllegalArgumentException("Use Java or Kotlin for MEAK Boot Native.");
        var model = candidates.isEmpty()
                ? new ModelFields(Construction.GENERATED, List.of(new Field("name", "String")))
                : readFields(pkg + "." + name, mongo, cp, lang);
        return new DomainModel(name, pkg, lang, spring, mongo, model.construction(), model.fields());
    }

    private static Construction construction(Class<?> type, List<java.lang.reflect.Field> fields, Language lang)
            throws ReflectiveOperationException {
        if (Modifier.isAbstract(type.getModifiers()))
            throw new IllegalArgumentException("Use a concrete model for " + type.getName());
        if (fields.get(0).getName().equals("id")) {
            var signature = fields.stream().map(java.lang.reflect.Field::getType).toArray(Class[]::new);
            for (var constructor : type.getDeclaredConstructors()) {
                if (!Modifier.isPrivate(constructor.getModifiers()) && Arrays.equals(signature, constructor.getParameterTypes()))
                    return Construction.CONSTRUCTOR;
            }
        }
        if (lang != Language.JAVA || Modifier.isPrivate(type.getDeclaredConstructor().getModifiers()))
            throw new IllegalArgumentException("Provide an accessible constructor matching all fields with id first for " + type.getName());
        if (fields.stream().allMatch(f -> Modifier.isPublic(f.getModifiers()) && !Modifier.isFinal(f.getModifiers())))
            return Construction.FIELDS;
        for (var field : fields) {
            var name = field.getName();
            var suffix = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            var setter = type.getMethod("set" + suffix, field.getType());
            java.lang.reflect.Method getter;
            try {
                getter = type.getMethod("get" + suffix);
            } catch (NoSuchMethodException e) {
                if (field.getType() != boolean.class) throw e;
                getter = type.getMethod("is" + suffix);
            }
            if (Modifier.isStatic(setter.getModifiers()) || Modifier.isStatic(getter.getModifiers())
                    || getter.getReturnType() != field.getType())
                throw new IllegalArgumentException("Provide matching instance getters and setters for " + field);
        }
        return Construction.SETTERS;
    }

    // Read declarations without running application static initializers.
    private static ModelFields readFields(String fqcn, boolean mongo, Set<File> cp, Language lang) throws IOException {
        var urls = new ArrayList<URL>();
        for (var file : cp) urls.add(file.toURI().toURL());
        try (var loader = new URLClassLoader(urls.toArray(URL[]::new), ClassLoader.getPlatformClassLoader())) {
            var type = Class.forName(fqcn, false, loader);
            var fields = Arrays.stream(type.getDeclaredFields()).filter(f -> !Modifier.isStatic(f.getModifiers())
                    && !f.isSynthetic() && !f.getName().startsWith("$")).toList();
            var idType = mongo ? String.class : Long.class;
            if (fields.size() < 2 || fields.stream().noneMatch(f -> f.getName().equals("id") && box(f.getType()) == idType))
                throw new IllegalArgumentException("Provide " + idType.getSimpleName() + " id and at least one editable field in " + fqcn);
            var construction = construction(type, fields, lang);
            var result = new ArrayList<Field>();
            for (var field : fields) {
                String name = field.getName();
                if (name.equals("id")) continue;
                if (name.equals("save") || name.equals("cancel"))
                    throw new IllegalArgumentException("Rename " + field + " to avoid a duplicate form button ID.");
                var valueType = box(field.getType());
                if (!name.matches("[a-z][a-zA-Z0-9]*") || RESERVED.contains(name) || SourceVersion.isKeyword(name)
                        || !Set.of(String.class, Long.class, Integer.class, Boolean.class, java.time.LocalDate.class).contains(valueType))
                    throw new IllegalArgumentException("Unsupported property " + field + ". Use simple lowerCamelCase String, Int, Long, Boolean or LocalDate properties.");
                result.add(new Field(name, valueType.getSimpleName()));
            }
            return new ModelFields(construction, List.copyOf(result));
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalArgumentException("Provide a compiled " + fqcn + " with a constructor in field order (id first), or a Java no-arg constructor and public getters/setters or writable public fields. Check: " + e.getMessage(), e);
        }
    }

    private static Class<?> box(Class<?> type) {
        if (type == long.class) return Long.class;
        if (type == int.class) return Integer.class;
        if (type == boolean.class) return Boolean.class;
        return type;
    }
}
