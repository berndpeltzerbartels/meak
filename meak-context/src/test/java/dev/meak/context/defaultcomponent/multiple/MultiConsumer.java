package dev.meak.context.defaultcomponent.multiple;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.Collection;

@Component
@Getter
public class MultiConsumer {
    @Inject
    private Collection<Handler> handlers;
}
