package dev.meak.context.defaultcomponent.fallback;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.Collection;

@Component
@Getter
public class FallbackCollectionConsumer {
    @Inject
    private Collection<Processor> processors;
}
