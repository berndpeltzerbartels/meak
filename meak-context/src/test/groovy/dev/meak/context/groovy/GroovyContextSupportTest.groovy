package dev.meak.context.groovy

import dev.meak.context.AppContext
import dev.meak.context.Bean
import dev.meak.context.Component
import dev.meak.context.Init
import dev.meak.context.Inject
import org.junit.jupiter.api.Test

import static org.assertj.core.api.Assertions.assertThat

class GroovyContextSupportTest {

    @Test
    void contextCreatesGroovyComponentsWithConstructorInjectionAndInvokesGroovyMethods() {
        def context = AppContext.builder()
                .withPackage('dev.meak.context.groovy')
                .build()

        def consumer = context.getSingleton(GroovyConstructorConsumer)
        def fieldConsumer = context.getSingleton(GroovyFieldConsumer)
        def beanConsumer = context.getSingleton(GroovyBeanConsumer)

        assertThat(consumer.initialized).isTrue()
        assertThat(fieldConsumer.message()).isEqualTo('field service')
        assertThat(beanConsumer.message()).isEqualTo('service product')
    }
}

@Component
class GroovyService {
    String message() {
        'service'
    }
}

class GroovyProduct {
    private final String value

    GroovyProduct(String value) {
        this.value = value
    }

    String value() {
        value
    }
}

@Component
class GroovyConstructorConsumer {
    private final GroovyService service
    boolean initialized

    GroovyConstructorConsumer(GroovyService service) {
        this.service = service
    }

    @Init
    void initialize() {
        initialized = true
    }

    @Bean
    GroovyProduct product() {
        new GroovyProduct(service.message() + ' product')
    }

    String message() {
        product().value()
    }
}

@Component
class GroovyBeanConsumer {
    private final GroovyProduct product

    GroovyBeanConsumer(GroovyProduct product) {
        this.product = product
    }

    String message() {
        product.value()
    }
}

@Component
class GroovyFieldConsumer {
    @Inject
    private GroovyService service

    String message() {
        'field ' + service.message()
    }
}
