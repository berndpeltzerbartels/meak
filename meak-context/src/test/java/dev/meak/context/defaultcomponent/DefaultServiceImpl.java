package dev.meak.context.defaultcomponent;

import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;

@Component
@DefaultComponent
public class DefaultServiceImpl implements Service {
    @Override
    public String getName() {
        return "default";
    }
}
