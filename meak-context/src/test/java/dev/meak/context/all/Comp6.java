package dev.meak.context.all;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Getter
@Component
@RequiredArgsConstructor
class Comp6 {
    private final Comp5 comp5;
}
