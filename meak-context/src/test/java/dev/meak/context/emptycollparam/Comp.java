package dev.meak.context.emptycollparam;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

import java.util.Collection;

@Component
@RequiredArgsConstructor
class Comp {

    @Getter
    private final Collection<Interf> components;
}
