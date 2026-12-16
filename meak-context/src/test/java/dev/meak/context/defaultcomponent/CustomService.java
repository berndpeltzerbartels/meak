package dev.meak.context.defaultcomponent;

import dev.meak.context.Component;

@Component
public class CustomService implements Service {
    @Override
    public String getName() {
        return "custom";
    }
}
