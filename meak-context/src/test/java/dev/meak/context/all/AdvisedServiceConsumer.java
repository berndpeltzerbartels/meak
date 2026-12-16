package dev.meak.context.all;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Getter
@Component
@RequiredArgsConstructor
class AdvisedServiceConsumer {
    private final AdvisedService advisedService;

    String describe() {
        return advisedService.describe();
    }
}
