package dev.meak.context.defaultcomponent.fallback;

import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;

@Component
@DefaultComponent
public class DefaultProcessor implements Processor {
    @Override
    public void process() {
        // default implementation
    }
}
