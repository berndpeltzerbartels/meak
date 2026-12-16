package dev.meak.context.all;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Getter
@Component
@RequiredArgsConstructor
class Comp1 {

    private final Comp3 comp3;

    @Inject
    private Comp2 comp2;

    @Bean
    Comp5 comp5(Comp4 comp4) {
        return new Comp5(comp4);
    }

    @Bean
    AdvisedBeanService advisedBeanService(Comp4 comp4) {
        return new AdvisedBeanServiceImpl(comp4);
    }

}
