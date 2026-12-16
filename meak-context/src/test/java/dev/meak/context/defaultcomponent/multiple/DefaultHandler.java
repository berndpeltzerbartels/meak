package dev.meak.context.defaultcomponent.multiple;

import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;

@Component
@DefaultComponent
public class DefaultHandler implements Handler {
    @Override
    public void handle() {
        // default implementation
    }
}
