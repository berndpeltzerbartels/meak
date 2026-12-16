package dev.meak.context.initmethod;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.context.Init;
import dev.meak.context.Inject;

@Component
@Getter
@RequiredArgsConstructor
class Comp1 {
    private final Comp3 comp3;

    @Inject
    private Comp2 comp2;

    private int result;

    @Init
    void init() {
        result = comp2.getInt() + comp3.getInt();
    }
}
