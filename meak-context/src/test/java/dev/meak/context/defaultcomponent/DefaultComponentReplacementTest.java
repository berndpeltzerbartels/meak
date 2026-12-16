package dev.meak.context.defaultcomponent;

import dev.meak.context.AppContext;
import dev.meak.context.defaultcomponent.beanmethod.Config;
import dev.meak.context.defaultcomponent.explicit.ExplicitDefaultProcessor;
import dev.meak.context.defaultcomponent.fallback.DefaultProcessor;
import dev.meak.context.defaultcomponent.fallback.FallbackCollectionConsumer;
import dev.meak.context.defaultcomponent.fallback.FallbackConsumer;
import dev.meak.context.defaultcomponent.multiple.CustomHandlerA;
import dev.meak.context.defaultcomponent.multiple.CustomHandlerB;
import dev.meak.context.defaultcomponent.multiple.DefaultHandler;
import dev.meak.context.defaultcomponent.multiple.MultiConsumer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultComponentReplacementTest {

    @Test
    void shouldReplaceDefaultComponentWithCustomImplementationForSingleValue() {
        var context = AppContext.builder()
                .withBasePackageClass(Service.class)
                .build();

        var consumer = context.getSingleton(ServiceConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getService()).isInstanceOf(CustomService.class);
        assertThat(consumer.getService()).isNotInstanceOf(DefaultServiceImpl.class);
    }

    @Test
    void shouldReplaceDefaultComponentWithCustomImplementationInCollection() {
        var context = AppContext.builder()
                .withBasePackageClass(Service.class)
                .build();

        var consumer = context.getSingleton(CollectionConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getServices()).hasSize(1);
        assertThat(consumer.getServices()).hasOnlyElementsOfType(CustomService.class);
        assertThat(consumer.getServices()).doesNotHaveAnyElementsOfTypes(DefaultServiceImpl.class);
    }

    @Test
    void shouldUseDefaultComponentWhenNoCustomImplementationExists() {
        var context = AppContext.builder()
                .withPackage("dev.meak.context.defaultcomponent.fallback")
                .build();

        var consumer = context.getSingleton(FallbackConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getProcessor()).isInstanceOf(DefaultProcessor.class);
    }

    @Test
    void shouldUseDefaultComponentInCollectionWhenNoCustomImplementationExists() {
        var context = AppContext.builder()
                .withPackage("dev.meak.context.defaultcomponent.fallback")
                .build();

        var consumer = context.getSingleton(FallbackCollectionConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getProcessors()).hasSize(1);
        assertThat(consumer.getProcessors()).hasOnlyElementsOfType(DefaultProcessor.class);
    }

    @Test
    void shouldPreferExplicitDefaultComponentOverScannedDefaultComponent() {
        var context = AppContext.builder()
                .withPackage("dev.meak.context.defaultcomponent.fallback")
                .withSingletonClass(ExplicitDefaultProcessor.class)
                .build();

        var consumer = context.getSingleton(FallbackConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getProcessor()).isInstanceOf(ExplicitDefaultProcessor.class);
        assertThat(consumer.getProcessor()).isNotInstanceOf(DefaultProcessor.class);
    }

    @Test
    void shouldNotCreateBeanMethodsFromDefaultComponentWhenCustomExists() {
        var context = AppContext.builder()
                .withPackage("dev.meak.context.defaultcomponent.beanmethod")
                .build();

        // DefaultConfigProvider hat eine @Bean Methode die Config erstellt
        // Diese sollte nicht ausgeführt werden, weil CustomConfigProvider existiert
        var configs = context.getSingletons(Config.class);
        assertThat(configs).hasSize(1);

        var config = context.getSingleton(Config.class);
        assertThat(config.getSource()).isEqualTo("custom");
    }

    @Test
    void shouldReplaceMultipleDefaultComponentsWithMultipleCustomImplementations() {
        var context = AppContext.builder()
                .withPackage("dev.meak.context.defaultcomponent.multiple")
                .build();

        var consumer = context.getSingleton(MultiConsumer.class);
        assertThat(consumer).isNotNull();
        assertThat(consumer.getHandlers()).hasSize(2);
        assertThat(consumer.getHandlers()).hasOnlyElementsOfTypes(CustomHandlerA.class, CustomHandlerB.class);
        assertThat(consumer.getHandlers()).doesNotHaveAnyElementsOfTypes(DefaultHandler.class);
    }
}
