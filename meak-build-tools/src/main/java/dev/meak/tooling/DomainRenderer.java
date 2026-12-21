package dev.meak.tooling;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static dev.meak.tooling.DomainModel.*;

final class DomainRenderer {
    private final DomainModel model;
    private final boolean kotlin;
    private final boolean groovy;
    private final String end;
    private final String id;
    private final String entity;
    private final Map<String, String> tokens = new LinkedHashMap<>();
    private final Map<String, String> files = new LinkedHashMap<>();

    DomainRenderer(DomainModel model) {
        this.model = model;
        kotlin = model.language() == Language.KOTLIN;
        groovy = model.language() == Language.GROOVY;
        end = kotlin ? "" : ";";
        id = model.id();
        entity = model.mongo() ? "Document" : "Entity";
        tokens.put("name", model.name());
        tokens.put("key", model.key());
        tokens.put("table", model.table());
        tokens.put("id", id);
        tokens.put("entity", entity);
        tokens.put("new", model.mongo() ? "new" : "0");
        tokens.put("existing", model.mongo() ? (kotlin ? "id != \"new\"" : "!\"new\".equals(id)") : (kotlin ? "id != 0L" : "id != 0"));
        tokens.put("component", model.spring() ? "org.springframework.stereotype.Component" : "dev.meak.context.Component");
        tokens.put("mapRow", mapRow());
        tokens.put("listMapping", "");
        tokens.put("arguments", join(", ", f -> "row." + f.name()));
        tokens.put("load", lines(f -> "        form." + f.name() + " = row." + f.name() + end));
        String setId = model.mongo() ? "        if (" + (kotlin ? "id == \"new\"" : "\"new\".equals(id)")
                + ") row.id = java.util.UUID.randomUUID().toString()" + end + "\n" : "";
        tokens.put("setId", setId);
        tokens.put("save", lines(f -> {
            String value = "form." + f.name();
            if (f.type().equals("String")) value += ".trim()";
            if (kotlin && f.type().equals("LocalDate")) value = "requireNotNull(" + value + ")";
            return "        row." + f.name() + " = " + value + end;
        }));
        tokens.put("createId", model.mongo() ? "\"new\"" : "0L");
        tokens.put("rowId", model.mongo() ? "\"1\"" : "1L");
        boolean mandatory = model.fields().stream().anyMatch(f -> !f.input().equals("checkbox") && !(kotlin && f.input().equals("number")));
        tokens.put("invalid", mandatory ? "        doc.getElementById(\"save\").click()" + end
                + "\n        assertNotNull(doc.getElementById(\"save\"))" + end : "");
        tokens.put("fill", lines(f -> testInput(f, false, false)));
        tokens.put("check", lines(f -> testInput(f, false, true)));
        tokens.put("edit", testInput(model.fields().get(0), true, false));
        tokens.put("changed", testInput(model.fields().get(0), true, true));
        tokens.put("inputs", lines(this::input));
        tokens.put("values", lines(f -> "            <span id=\"" + f.name() + "-${item.id}\">${item." + f.name() + "}</span>"));
    }

    Map<String,String> render() throws IOException {
        if (!model.existing()) source("", domain());
        source(entity, data(false));
        source("Form", data(true));
        source("Repository", repository());
        if (!model.mongo()) source("Schema", schema());
        source("Service", service());
        source("Mapper", template("mapper"));
        source("ServiceImpl", template("service"));
        source("sPage", "import dev.meak.Page" + end + "\n\n@Page(\"/@table@.html\")\n"
                + (kotlin ? "class @name@sPage" : "public class @name@sPage {}"));
        source("ListFrontlet", template("list"));
        source("FormFrontlet", template("form"));
        html("sPage", "page");
        html("ListFrontlet", "list");
        html("FormFrontlet", "form");
        source("sPageTest", template("test"));
        return files;
    }

    private String mapRow() {
        var mode = model.construction();
        if (mode != Construction.SETTERS && mode != Construction.FIELDS)
            return "        return new " + model.name() + "(row.id, @arguments@);";
        var body = new StringBuilder("        var item = new ").append(model.name()).append("();\n");
        var fields = new java.util.ArrayList<Field>();
        fields.add(new Field("id", id));
        fields.addAll(model.fields());
        for (var field : fields) {
            body.append("        item.");
            if (mode == Construction.SETTERS)
                body.append("set").append(field.label()).append("(row.").append(field.name()).append(");\n");
            else
                body.append(field.name()).append(" = row.").append(field.name()).append(";\n");
        }
        return body.append("        return item;").toString();
    }

    private String domain() {
        if (kotlin) return "data class @name@(val id: " + id + ", val name: String)";
        if (groovy) return "@groovy.transform.Canonical\nclass @name@ {\n    " + id + " id\n    String name\n}";
        return "public record @name@(" + id + " id, String name) {}";
    }

    private String data(boolean form) {
        StringBuilder text = new StringBuilder();
        if (model.fields().stream().anyMatch(f -> f.type().equals("LocalDate")))
            text.append("import java.time.LocalDate").append(end).append("\n");
        if (form) {
            text.append("import dev.meak.validation.Mandatory").append(end).append("\n");
            if (model.fields().stream().anyMatch(f -> f.input().equals("email")))
                text.append("import dev.meak.validation.EMail").append(end).append("\n");
            text.append("\n");
        } else {
            var annotation = model.mongo() ? "MongoDocument" : "Entity";
            text.append("import dev.meak.").append(model.mongo() ? "mongodb." : "sql.").append(annotation)
                .append(end).append("\n\n@").append(annotation).append("(\"@table@\")\n");
        }
        text.append(kotlin ? "class " : "public class ").append("@name@").append(form ? "Form" : entity).append(" {\n");
        if (!form) text.append(property(new Field("id", id), false)).append("\n");
        for (var field : model.fields()) {
            if (form && !field.type().equals("Boolean")) {
                String prefix = kotlin ? "@field:" : "@";
                text.append("    ").append(prefix).append("Mandatory\n");
                if (field.type().equals("String")) text.append("    ").append(prefix).append("dev.meak.validation.MaxLength(254)\n");
                if (field.input().equals("email")) text.append("    ").append(prefix).append("EMail\n");
            }
            text.append(property(field, form)).append("\n");
        }
        return text.append("}").toString();
    }

    private String property(Field field, boolean form) {
        if (!kotlin) return "    public " + field.type() + " " + field.name() + ";";
        if (field.type().equals("LocalDate")) {
            return form ? "    var " + field.name() + ": LocalDate? = null"
                    : "    lateinit var " + field.name() + ": LocalDate";
        }
        var type = field.type().equals("Integer") ? "Int" : field.type();
        String initial = switch (type) {
            case "Long" -> "0L";
            case "Int" -> "0";
            case "Boolean" -> "false";
            default -> "\"\"";
        };
        return "    var " + field.name() + ": " + type + " = " + initial;
    }

    private String repository() {
        String prefix = model.mongo() ? "Mongo" : "";
        String path = "import dev.meak." + (model.mongo() ? "mongodb." : "sql.") + prefix;
        return path + "CrudRepository" + end + "\n" + path + "Repository" + end + "\n\n@" + prefix + "Repository\n"
                + (kotlin ? "interface @name@Repository : " : "public interface @name@Repository extends ")
                + prefix + "CrudRepository<@name@" + entity + ", " + id + ">" + (kotlin ? "" : " {}");
    }

    private String service() {
        if (kotlin) return """
                interface @name@Service {
                    fun all(): List<@name@>
                    fun form(id: @id@): @name@Form
                    fun save(id: @id@, form: @name@Form)
                    fun delete(id: @id@)
                }
                """;
        return """
                import java.util.List;

                public interface @name@Service {
                    List<@name@> all();
                    @name@Form form(@id@ id);
                    void save(@id@ id, @name@Form form);
                    void delete(@id@ id);
                }
                """;
    }

    private String schema() {
        return "import dev.meak.ddl.Change" + end + "\nimport dev.meak.ddl.ChangeSet" + end + "\nimport dev.meak.ddl.DDL" + end
                + "\n\n@ChangeSet(\"@table@\")\n" + (kotlin ? "" : "public ") + "class @name@Schema {\n"
                + "    @Change(\"001-create\")\n    " + (kotlin ? "fun create@name@s(ddl: DDL)" : "public void create@name@s(DDL ddl)") + " {\n"
                + "        " + (kotlin ? "val" : "var") + " table = ddl.createTable(\"@table@\")" + end
                + "\n        table.addColumn(\"id\").bigint().generatedIdentity().primaryKey()" + end + "\n"
                + lines(f -> "        table.addColumn(\"" + f.column() + "\")." + f.sql() + ".notNull()" + end)
                + "\n    }\n}";
    }

    private String testInput(Field field, boolean edited, boolean check) {
        String input = "doc.getInputElementById(\"" + field.name() + "\")";
        if (field.input().equals("checkbox")) {
            if (!check) return "        " + input + ".click()" + end;
            return "        assert" + (edited ? "False" : "True") + "(" + input + ".isChecked())" + end;
        }
        String value = switch (field.input()) {
            case "email" -> edited ? "other@example.org" : "first@example.org";
            case "date" -> edited ? "2025-03-02" : "2025-03-01";
            default -> field.type().equals("String") ? (edited ? "Updated" : "Example") : (edited ? "8" : "7");
        };
        return check ? "        assertEquals(\"" + value + "\", " + input + ".getValue())" + end
                : "        " + input + ".setValue(\"" + value + "\")" + end;
    }

    private String input(Field f) {
        String input = "        <label for=\"" + f.name() + "\">" + f.label() + "</label>\n"
                + "        <input id=\"" + f.name() + "\" type=\"" + f.input() + "\" m:binding=\"" + f.name() + "\""
                + (f.type().equals("String") ? " maxlength=\"254\"" : "") + "/>";
        return f.type().equals("Boolean") ? input : input + "\n        <m:message message-for=\"" + f.name() + "\"/>";
    }

    private String lines(Function<Field,String> fn) { return join("\n", fn); }

    private String join(String separator, Function<Field,String> fn) {
        return model.fields().stream().map(fn).collect(Collectors.joining(separator));
    }

    private String template(String base) throws IOException {
        String text = resource(base + (kotlin ? ".kt" : ".java") + ".tpl");
        if (groovy) text = text.replace("var ", "def ").replace("@MeakTest({", "@MeakTest([").replace(".class})", ".class])");
        return text;
    }

    private String resource(String path) throws IOException {
        try (var in = DomainRenderer.class.getResourceAsStream("/domain/" + path)) {
            if (in == null) throw new IOException("Missing MEAK template: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void source(String suffix, String body) {
        String prefix = suffix.endsWith("Test") ? "src/test/" : "src/main/";
        String path = prefix + model.language().dir() + "/" + model.folder() + model.name() + suffix + "." + model.language().extension;
        files.put(path, "package " + model.pkg() + end + "\n\n" + expand(body).stripTrailing() + "\n");
    }

    private void html(String suffix, String template) throws IOException {
        String dir = model.language() == Language.JAVA ? "java" : "resources";
        files.put("src/main/" + dir + "/" + model.folder() + model.name() + suffix + ".html", expand(resource(template + ".html")));
    }

    private String expand(String body) {
        for (var entry : tokens.entrySet()) body = body.replace("@" + entry.getKey() + "@", entry.getValue());
        return body;
    }
}
