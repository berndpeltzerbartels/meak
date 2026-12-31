package dev.meak.gson;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import dev.meak.ServerOnly;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ServerOnlyTest {
    private final Gson gson = new GsonFactory().gson();

    static class Base {
        @ServerOnly @SerializedName(value = "key", alternate = "oldKey")
        private String token = "internal";
    }
    static class Account extends Base {
        String name = "Ada";
    }
    record Group(List<Account> members, @ServerOnly int quota) {}

    record Envelope<T>(T data) {}
    record Plain(String key) {}

    @Test
    void cachedGenericAdaptersKeepProtectionLocalToEachTypeAndReader() {
        var plain = new com.google.gson.reflect.TypeToken<Envelope<Plain>>() {}.getType();
        var protectedType = new com.google.gson.reflect.TypeToken<Envelope<Account>>() {}.getType();
        var body = "{\"data\":{\"key\":\"public\"}}";
        java.util.stream.IntStream.range(0, 100).parallel().forEach(i -> {
            Envelope<Plain> result = HttpJsonReader.read(gson, body, plain);
            assertEquals("public", result.data().key());
            assertThrows(ServerOnlyInputException.class, () -> HttpJsonReader.read(gson, body, protectedType));
        });
    }

    public enum Status {
        READY;
        @ServerOnly private final String key = "hidden";
        public String getKey() { return key; }
        public String getLabel() { return "Ready"; }
    }

    @Test
    void enumAdapterDoesNotExposeAnnotatedBackingFields() {
        var json = gson.toJsonTree(Status.READY).getAsJsonObject();
        assertEquals("Ready", json.get("label").getAsString());
        assertFalse(json.has("key"));
    }

    @Test
    void omitsProtectedPropertiesEvenInsideNestedCollections() {
        var group = new Group(List.of(new Account()), 3);
        assertEquals("{\"data\":{\"members\":[{\"name\":\"Ada\"}]}}", gson.toJson(Map.of("data", group)));
    }

    @Test
    void rejectsSuppliedPropertiesIncludingAliasesAndNullButAllowsOmission() {
        for (String key : List.of("key", "oldKey", "token")) {
            String json = "{\"members\":[{\"" + key + "\":null}]}";
            assertThrows(JsonParseException.class, () -> gson.fromJson(json, Group.class));
        }
        assertThrows(JsonParseException.class, () -> gson.fromJson("{\"quota\":7}", Group.class));
        var group = gson.fromJson("{\"members\":[{\"name\":\"Lin\"}]}", Group.class);
        assertEquals("Lin", group.members().get(0).name);
        assertEquals("internal", ((Base) group.members().get(0)).token);
        assertEquals(0, group.quota());
    }
}
