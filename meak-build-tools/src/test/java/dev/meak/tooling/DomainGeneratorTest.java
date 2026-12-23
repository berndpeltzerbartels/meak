package dev.meak.tooling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DomainGeneratorTest {
    @TempDir Path root;

    private void write(String path, String content) throws IOException {
        var file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private DomainModel detect(String name, String... modules) throws IOException {
        return DomainModel.detect(root, name, Set.of(modules), Set.of());
    }

    @Test void refusesMissingAndConflictingInputs() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> detect("../bad"));
        assertThrows(IllegalArgumentException.class, () -> detect("Customer", "meak-boot", "meak-sql"));
        write("src/main/java/example/Application.java",
                "package example; // @SpringBootApplication\n@MeakBootApplication class Application {}");
        assertThrows(IllegalArgumentException.class, () -> detect("Customer", "meak-boot"));
        assertThrows(IllegalArgumentException.class, () -> detect("Customer", "meak-boot", "meak-sql", "meak-mongodb"));
        assertThrows(IllegalArgumentException.class, () -> detect("Customer", "meak-spring", "meak-sql"));
        assertTrue(detect("Customer", "meak-boot-native", "meak-mongodb").mongo());
        for (String db : List.of("h2", "postgresql", "mysql", "mariadb", "sqlserver", "oracle",
                "local-credentials-sql", "idp-credentials-sql")) {
            assertFalse(detect("Customer", "meak-boot", "meak-" + db).mongo(), db);
            assertThrows(IllegalArgumentException.class,
                    () -> detect("Customer", "meak-boot", "meak-" + db, "meak-mongodb"));
        }
        assertEquals("example.customer", detect("Customer", "meak-boot-native", "meak-sql").pkg());
        write("src/main/kotlin/example/Other.kt", "package example\n@SpringBootApplication class Other");
        assertThrows(IllegalArgumentException.class, () -> detect("Customer", "meak-boot", "meak-sql"));
    }

    @Test void existingModelDeterminesLanguageAndFieldsWithoutInitialization() throws IOException {
        write("src/main/kotlin/example/Application.kt", "package example\n@MeakBootApplication class Application");
        String path = "src/main/java/example/book/Book.java";
        write(path, """
                package example.book;
                public record Book(Long id, String title, int copies) {
                    static { if (true) throw new AssertionError("Model initialized"); }
                }
                """);
        var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
        assertEquals(0, compiler.run(null, null, null, "-proc:none", "-d", root.toString(), root.resolve(path).toString()));
        var cp = Set.of(root.toFile());
        var model = DomainModel.detect(root, "Book", Set.of("meak-boot", "meak-sql"), cp);
        assertEquals(DomainModel.Language.JAVA, model.language());
        assertEquals(List.of(new DomainModel.Field("title", "String"), new DomainModel.Field("copies", "Integer")), model.fields());
        assertThrows(IllegalArgumentException.class, () -> DomainModel.detect(root, "Book", Set.of("meak-boot", "meak-mongodb"), cp));
    }

    @Test void generatesDateFieldForExistingMongoModel() throws IOException {
        write("src/main/java/example/Application.java", "package example; @MeakBootApplication class Application {}");
        String path = "src/main/java/example/book/Book.java";
        write(path, "package example.book; public record Book(String id, java.time.LocalDate published) {}");
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-proc:none", "-d", root.toString(), root.resolve(path).toString()));
        var model = DomainModel.detect(root, "Book", Set.of("meak-boot", "meak-mongodb"), Set.of(root.toFile()));
        assertEquals(List.of(new DomainModel.Field("published", "LocalDate")), model.fields());
        String output = String.join("\n", new DomainRenderer(model).render().values());
        assertTrue(output.contains("type=\"date\" m:binding=\"published\""));
        assertTrue(output.contains("public LocalDate published;"));
    }

    @Test void mapsJavaBeansAndPublicFieldsWithoutAnAllArgsConstructor() throws IOException {
        write("src/main/java/example/Application.java", "package example; @MeakBootApplication class Application {}");
        for (var body : List.of("public String title; public Long id;", """
                private String title;
                private Long id;
                public String getTitle() { return title; }
                public void setTitle(String value) { title = value; }
                public Long getId() { return id; }
                public void setId(Long value) { id = value; }
                """)) {
            String path = "src/main/java/example/book/Book.java";
            write(path, "package example.book; public class Book { " + body + " }");
            var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
            assertEquals(0, compiler.run(null, null, null, "-proc:none", "-d", root.toString(), root.resolve(path).toString()));
            var model = DomainModel.detect(root, "Book", Set.of("meak-boot", "meak-sql"), Set.of(root.toFile()));
            var files = new DomainRenderer(model).render();
            var mapper = files.get("src/main/java/example/book/BookMapper.java");
            assertTrue(mapper.contains(body.startsWith("public") ? "item.title = row.title;" : "item.setTitle(row.title);"));
            var schema = files.get("src/main/java/example/book/BookSchema.java");
            assertTrue(schema.contains("\nclass BookSchema {"));
            assertTrue(schema.contains("\n    void createBooks(DDL ddl)"));
            assertFalse(files.containsKey(path));
        }
    }

    @Test void rendersAllVariantsFromTheSameFields() throws IOException {
        for (var language : DomainModel.Language.values()) {
            for (boolean spring : List.of(true, false)) {
                for (boolean mongo : List.of(true, false)) {
                    var model = new DomainModel("Book", "example.book", language, spring, mongo, DomainModel.Construction.CONSTRUCTOR,
                            List.of(new DomainModel.Field("title", "String"), new DomainModel.Field("copies", "Integer"),
                                    new DomainModel.Field("published", "LocalDate")));
                    var files = new DomainRenderer(model).render();
                    String all = String.join("\n", files.values());
                    assertFalse(files.keySet().stream().anyMatch(k -> k.endsWith("/Book." + language.extension)));
                    assertEquals(3, files.keySet().stream().filter(k -> k.endsWith(".html")).count());
                    assertFalse(all.contains("LocalDate.MIN"));
                    if (language == DomainModel.Language.KOTLIN) {
                        assertTrue(all.contains("var published: LocalDate? = null"));
                        assertTrue(all.contains("lateinit var published: LocalDate"));
                        assertTrue(all.contains("row.published = requireNotNull(form.published)"));
                    }
                    String prefix = "src/main/" + language.dir() + "/example/book/Book";
                    if (language == DomainModel.Language.JAVA) {
                        for (String type : java.util.List.of("sPage", "ListFrontlet", "FormFrontlet")) {
                            String controller = files.get(prefix + type + ".java");
                            assertTrue(controller.contains("class Book" + type));
                            assertFalse(controller.contains("public "), controller);
                        }
                    }
                    var mapper = files.get(prefix + "Mapper." + language.extension);
                    var service = files.get(prefix + "ServiceImpl." + language.extension);
                    assertTrue(mapper.contains(spring ? "org.springframework.stereotype.Component" : "dev.meak.context.Component"));
                    assertTrue(mapper.contains("form.title = row.title"));
                    assertTrue(mapper.contains("row.title = form.title.trim()"));
                    assertFalse(mapper.contains("repository"));
                    assertTrue(service.contains("BookMapper"));
                    assertTrue(service.contains("mapper.update(form, row)"));
                    assertFalse(service.contains("row.title"));
                    assertEquals(mongo, service.contains("UUID.randomUUID()"));
                    assertTrue(all.contains("dev.meak.validation.MaxLength(254)"));
                    assertTrue(all.contains("createsEditsAndDeletes"));
                    assertTrue(all.contains("getElementById(\"add\").click()"));
                    assertTrue(all.contains("getElementById(\"delete-1\").click()"));
                    assertTrue(all.contains("BookListFrontlet"));
                    assertTrue(all.contains("BookFormFrontlet"));
                    assertTrue(all.contains("m:binding=\"copies\""));
                    assertTrue(all.contains("openPage(\"/books.html\")"));
                    assertTrue(all.contains(spring ? "org.springframework.stereotype.Component" : "dev.meak.context.Component"));
                    assertEquals(mongo, all.contains("MongoCrudRepository"));
                    assertEquals(!mongo, all.contains("@ChangeSet"));
                    assertFalse(all.matches("(?s).*@[a-z]+@.*"));
                }
            }
        }
    }

    @Test void previewAndConflictsLeaveSourcesUntouched() throws IOException {
        var files = new LinkedHashMap<String,String>();
        files.put("src/First.java", "first");
        files.put("src/Last.java", "last");
        DomainGenerator.write(root, files, true);
        assertFalse(Files.exists(root.resolve("src")));
        write("src/Last.java", "mine");
        DomainGenerator.write(root, files, true);
        assertEquals("mine", Files.readString(root.resolve("src/Last.java")));
        assertFalse(Files.exists(root.resolve("src/First.java")));
        assertThrows(IllegalArgumentException.class, () -> DomainGenerator.write(root, files, false));
        assertEquals("mine", Files.readString(root.resolve("src/Last.java")));
        assertFalse(Files.exists(root.resolve("src/First.java")));
    }
}
