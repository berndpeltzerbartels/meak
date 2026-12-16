package dev.meak.context.all;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Getter
@Component
@RequiredArgsConstructor
class AdvisedBeanConsumer {
    private final AdvisedBeanService advisedBeanService;

    String describe() {
        return advisedBeanService.describe();
    }
}
