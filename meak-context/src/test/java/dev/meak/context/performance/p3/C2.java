package dev.meak.context.performance.p3;

import lombok.RequiredArgsConstructor;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Init;
import dev.meak.context.performance.XI;

@Component
@RequiredArgsConstructor
public class C2 implements XI {

    private final C9 c9;

    @Bean
    C4 c4() {
        return new C4(c9);
    }

    @Init
    void init0() {

    }

    @Init
    void init1() {

    }

    @Init
    void init2() {

    }

    @Init
    void init3() {

    }

    @Init
    void init4() {

    }
}
