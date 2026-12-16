package dev.meak.context.arrayfieldconstructor;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Component
@Getter
@RequiredArgsConstructor
class ComponentWithArrayField {
    private final Interf1[] field;
}
