package dev.meak.context;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReplacedDefaultDependencyTest {
    interface Publisher {}
    static class Transport {}
    static class CustomPublisher implements Publisher {}

    @DefaultComponent
    static class DefaultPublisher implements Publisher {
        DefaultPublisher(Transport transport) {}
    }

    @Test
    void resolvingTransportCannotResurrectAReplacedDefault() {
        var context = AppContext.builder()
                .withSingletonClass(DefaultPublisher.class)
                .withSingletonClass(Transport.class)
                .withSingletonClass(CustomPublisher.class)
                .build();
        assertThat(context.getSingletons(Publisher.class)).containsExactly(context.getSingleton(CustomPublisher.class));
        assertThat(context.getOptionalSingleton(DefaultPublisher.class)).isEmpty();
    }
}
