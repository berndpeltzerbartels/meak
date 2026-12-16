package dev.meak.context.simplefield;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Component
@Getter
@RequiredArgsConstructor
class Comp2 {
    private final Comp3 comp3;
}
