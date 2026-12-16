package dev.meak.context.beanmethod;

import lombok.Getter;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Getter
@Component
class Comp1 {

    @Inject
    private Comp2 comp2;

    @Bean
    Comp3 comp3() {
        return new Comp3(comp2);
    }

}
