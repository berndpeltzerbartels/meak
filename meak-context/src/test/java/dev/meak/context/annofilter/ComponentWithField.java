package dev.meak.context.annofilter;

import lombok.Getter;
import dev.meak.context.Component;
import dev.meak.context.Inject;

import java.util.Collection;

@Component
@Getter
class ComponentWithField {
    @Inject(annotatedWith = TestAnnotation.class)
    private Collection<Object> field1;

}
