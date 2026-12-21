package dev.meak.validation;

import java.util.List;
import java.util.Map;

/** Provides HTTP validation without coupling the transport module to a validator implementation. */
public interface RequestBodyValidator {
    Map<String, List<String>> validateBody(Object value);
}
