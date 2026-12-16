package dev.meak.context.defaultcomponent.explicit;

import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;
import dev.meak.context.defaultcomponent.fallback.Processor;

@Component
@DefaultComponent
public class ExplicitDefaultProcessor implements Processor {
    @Override
    public void process() {
        // explicitly registered default implementation
    }
}
