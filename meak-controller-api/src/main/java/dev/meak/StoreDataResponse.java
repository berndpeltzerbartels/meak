package dev.meak;

import lombok.NonNull;

import java.util.Map;

/**
 * Common contract for response types that can update browser-side store data.
 *
 * @param <T> concrete response type for fluent method chaining
 */
public interface StoreDataResponse<T extends StoreDataResponse<T>> extends Response {

    Map<String, Object> getLocalStorage();

    Map<String, Object> getSessionStorage();

    Map<String, Object> getClientState();

    /**
     * Writes a value to browser localStorage after the response is processed.
     * Use {@code null} as value to remove the key.
     */
    default T localStorage(@NonNull String key, Object value) {
        getLocalStorage().put(key, value);
        return self();
    }

    /**
     * Writes a value to browser sessionStorage after the response is processed.
     * Use {@code null} as value to remove the key.
     */
    default T sessionStorage(@NonNull String key, Object value) {
        getSessionStorage().put(key, value);
        return self();
    }

    /**
     * Writes a short-lived client-state value after the response is processed.
     * Use {@code null} as value to remove the key.
     */
    default T clientState(@NonNull String key, Object value) {
        getClientState().put(key, value);
        return self();
    }

    @SuppressWarnings("unchecked")
    private T self() {
        return (T) this;
    }
}
