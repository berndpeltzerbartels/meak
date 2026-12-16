package dev.meak.context.simplefield;


import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Component
@Getter
class Comp1 {
    @Inject
    private Comp2 comp2;
}
