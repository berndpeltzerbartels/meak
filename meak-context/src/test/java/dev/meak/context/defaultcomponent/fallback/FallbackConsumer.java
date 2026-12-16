package dev.meak.context.defaultcomponent.fallback;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Component
@Getter
public class FallbackConsumer {
    @Inject
    private Processor processor;
}
