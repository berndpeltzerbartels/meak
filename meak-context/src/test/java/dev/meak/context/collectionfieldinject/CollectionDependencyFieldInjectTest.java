package dev.meak.context.collectionfieldinject;

import dev.meak.context.AppContext;
import org.junit.jupiter.api.Test;

import static dev.meak.utils.lang.CollectionUtils.findElementOfType;
import static org.assertj.core.api.Assertions.assertThat;

class CollectionDependencyFieldInjectTest {


    @Test
    void collectionField() {

        var singletons = AppContext.getInstance(getClass()).getSingletons();

        var comp1 = findElementOfType(singletons, Comp1.class);
        var comp2 = findElementOfType(singletons, Comp2.class);
        var comp3 = findElementOfType(singletons, Comp3.class);

        assertThat(comp1).isNotNull();
        assertThat(comp2).isNotNull();
        assertThat(comp3).isNotNull();

        assertThat(comp1.getField1()).containsExactlyInAnyOrder(comp2, comp3);

        assertThat(comp1.getField2()).hasSize(2);
        assertThat(comp1.getField2().contains(comp2)).isTrue();
        assertThat(comp1.getField2().contains(comp3)).isTrue();

    }
}
