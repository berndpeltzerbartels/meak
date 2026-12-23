package dev.meak.context;

import org.graalvm.polyglot.Value;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.Function;

public final class PolyglotPromises {

    private static final ThreadLocal<Invocation> current = new ThreadLocal<>();

    private PolyglotPromises() {
    }

    public static Object execute(Supplier<Object> invocation) {
        return execute(null, invocation);
    }

    // DOM listeners run later on the test thread. Capture the owning JS context
    // while JS registers the listener so clicks and background pushes share its gate.
    public static Function<Object, Object> domListener(Function<Object, Object> listener) {
        var state = current.get();
        Object gate = state == null ? null : state.gate;
        return event -> execute(gate, () -> listener.apply(event));
    }

    static Object execute(Object gate, Supplier<Object> invocation) {
        var outer = current.get();
        if (outer != null) return invoke(outer, gate, invocation);
        var state = new Invocation();
        current.set(state);
        try {
            var result = invoke(state, gate, invocation);
            while (state.failure == null && !state.callbacks.isEmpty()) {
                state.callbacks.removeFirst().run();
            }
            if (state.failure != null) {
                throw state.failure;
            }
            return result;
        } catch (RuntimeException e) {
            // A rejected JS promise can mask the original server exception.
            if (state.failure != null && state.failure != e) {
                state.failure.addSuppressed(e);
                throw state.failure;
            }
            throw e;
        } finally {
            current.remove();
        }
    }

    static void reportControllerFailure(Throwable failure) {
        var state = current.get();
        if (state == null || state.failure != null) {
            // Direct invokeBackend calls inspect the HTTP response themselves.
            return;
        }
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        Throwable cause = failure;
        while (cause.getCause() != null && seen.add(cause)) {
            cause = cause.getCause();
        }
        state.failure = new IllegalStateException("Unhandled controller failure: " + cause, failure);
    }

    static void afterJavascript(Runnable callback) {
        var state = current.get();
        if (state == null) {
            callback.run();
        } else {
            state.callbacks.addLast(callback);
        }
    }

    private static Object invoke(Invocation state, Object gate, Supplier<Object> invocation) {
        if (gate == null) return await(invocation.get());
        // Settle the promise inside the gate, but deliver follow-up events outside
        // it. Holding two browser locks during a broadcast could deadlock clients.
        synchronized (gate) {
            var previous = state.gate;
            state.gate = gate;
            try {
                return await(invocation.get());
            } finally {
                state.gate = previous;
            }
        }
    }

    private static final class Invocation {
        private Object gate;
        private final ArrayDeque<Runnable> callbacks = new ArrayDeque<>();
        private RuntimeException failure;
    }

    public static Object await(Object value) {
        if (!(value instanceof Value polyglotValue) || !isPromise(polyglotValue)) {
            return value;
        }

        var completed = new AtomicBoolean(false);
        var result = new AtomicReference<>();
        var error = new AtomicReference<>();

        polyglotValue.invokeMember("then",
                (Consumer<Object>) resolved -> {
                    result.set(resolved);
                    completed.set(true);
                },
                (Consumer<Object>) rejected -> {
                    error.set(rejected);
                    completed.set(true);
                });

        if (!completed.get()) {
            throw new IllegalStateException("JavaScript Promise did not settle synchronously in the integration-test runtime");
        }
        if (error.get() != null) {
            throw new RuntimeException("JavaScript Promise was rejected: " + error.get());
        }
        return result.get();
    }

    private static boolean isPromise(Value value) {
        return value.hasMember("then") && value.getMember("then").canExecute();
    }
}
