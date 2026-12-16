package dev.meak.deserialize;

import lombok.NonNull;
import dev.meak.ImportInstances;

@ImportInstances
public interface DeserializationPostProcessor {

    void postProcess(@NonNull DeserializationContext deserializationContext, @NonNull Object value, @NonNull PostProcessingResults results);
}
