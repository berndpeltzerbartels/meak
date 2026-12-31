package dev.meak.gson;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Type;
import java.util.Set;

/** Reads a typed request body with Gson's adapters and checks protected names as they are consumed. */
public final class HttpJsonReader extends JsonReader {
    private int depth;
    private int guardedDepth = -1;
    private Set<String> forbidden;

    private HttpJsonReader(String body) {
        super(new StringReader(body));
    }

    public static <T> T read(Gson gson, String body, Type type) {
        try (var reader = new HttpJsonReader(body)) {
            T result = gson.fromJson(reader, type);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new JsonSyntaxException("Trailing data after JSON body");
            }
            return result;
        } catch (IOException e) {
            throw new JsonSyntaxException(e);
        }
    }

    // Only adapters with protected fields enter a scope. The call stack restores the parent
    // even for recursive DTOs. Untyped map keys and unrelated nested objects keep their names.
    <T> T readProtected(TypeAdapter<T> delegate, Set<String> names) throws IOException {
        int previousDepth = guardedDepth;
        var previousNames = forbidden;
        guardedDepth = depth + 1;
        forbidden = names;
        try {
            return delegate.read(this);
        } finally {
            guardedDepth = previousDepth;
            forbidden = previousNames;
        }
    }

    @Override
    public void beginObject() throws IOException {
        super.beginObject();
        depth++;
    }

    @Override
    public void endObject() throws IOException {
        super.endObject();
        depth--;
    }

    @Override
    public String nextName() throws IOException {
        String name = super.nextName();
        if (depth == guardedDepth && forbidden.contains(name)) throw new ServerOnlyInputException();
        return name;
    }
}
