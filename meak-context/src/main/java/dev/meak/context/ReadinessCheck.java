package dev.meak.context;

/** A dependency probe for the optional HTTP readiness endpoint. Implementations should bound their own I/O. */
@FunctionalInterface
public interface ReadinessCheck {
    boolean ready() throws Exception;
}
