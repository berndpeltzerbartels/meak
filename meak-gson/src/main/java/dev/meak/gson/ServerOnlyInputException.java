package dev.meak.gson;

import com.google.gson.JsonParseException;

/** Signals a forbidden input without including the submitted value. */
public final class ServerOnlyInputException extends JsonParseException {
    public ServerOnlyInputException() {
        super("Cannot submit a @ServerOnly field");
    }
}
