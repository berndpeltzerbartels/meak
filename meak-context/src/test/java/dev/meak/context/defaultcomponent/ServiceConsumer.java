package dev.meak.context.defaultcomponent;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Component
@Getter
public class ServiceConsumer {
    @Inject
    private Service service;
}
