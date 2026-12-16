package dev.meak.context.collectionfieldinject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.Collection;

@Component
@Getter
@RequiredArgsConstructor
class Comp1 {
    @Inject
    private Collection<Interf1> field1;

    @Inject
    private Collection<? extends Interf1> field2;
}
