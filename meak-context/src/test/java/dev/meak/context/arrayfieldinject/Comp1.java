package dev.meak.context.arrayfieldinject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.context.Inject;

@Component
@Getter
@RequiredArgsConstructor
class Comp1 {
    @Inject
    private Interf1[] field;
}
