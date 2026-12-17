package dev.meak.context.singletonwithcollection;

import dev.meak.context.AppContext;
import dev.meak.context.AppContextBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.meak.utils.lang.CollectionUtils.findElementOfType;
import static org.assertj.core.api.Assertions.assertThat;

class SingletonWithCollectionTest {

    @Test
    void shouldInjectPreExistingSingletonIntoCollectionDependency() {
        // Reproduces the Spring collection-injection problem:
        // 1. A pre-existing Spring bean implements an interface collected by MEAK.
        // 2. The bean is added to the singletons collection.
        // 3. An MEAK component depends on Collection<MySPI>.
        // 4. Building the MEAK context should still expose the pre-existing bean.
        
        MyImplementation preExistingBean = new MyImplementation("spring-bean");
        
        AppContext context = AppContextBuilder.createInstance()
                .withSingletons(List.of(preExistingBean))
                .withSingletonClasses(ConsumerWithCollection.class)
                .build();

        var consumer = findElementOfType(context.getSingletons(), ConsumerWithCollection.class);
        
        assertThat(consumer).isNotNull();
        assertThat(consumer.getInstances())
                .as("Collection should contain the pre-existing singleton")
                .hasSize(1)
                .contains(preExistingBean);
    }
}
