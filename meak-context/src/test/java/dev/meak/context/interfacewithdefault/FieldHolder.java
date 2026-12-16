package dev.meak.context.interfacewithdefault;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.List;

@Getter
@Component
@RequiredArgsConstructor
class FieldHolder {
    private final List<Interf> fieldByConstructor;

    @Inject
    private List<Interf> injectedField;

}
