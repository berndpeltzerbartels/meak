package dev.meak.context;

/**
 * Runtime exception thrown while building or using a MEAK application context.
 */
public class AppContextException extends RuntimeException {
    /**
     * Creates an exception with a context error message.
     */
    public AppContextException(String message) {
        super(message);
    }

    AppContextException(Throwable cause) {
        super(cause);
    }

    AppContextException(String message, Throwable cause) {
        super(message, cause);
    }
}
