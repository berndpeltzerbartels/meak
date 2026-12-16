package dev.meak.context.defaultcomponent;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.Collection;

@Component
@Getter
public class CollectionConsumer {
    @Inject
    private Collection<Service> services;
}
