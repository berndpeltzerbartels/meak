package test.lifecycle;

import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;
import dev.meak.context.EventEmitter;
import dev.meak.context.EventListener;
import dev.meak.context.Init;
import dev.meak.context.Inject;
import dev.meak.context.IntegrationTestContext;
import dev.meak.context.Service;
import dev.meak.context.Value;
import dev.meak.http.Controller;
import dev.meak.http.Get;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceLifecycleTest {
    @Test
    void scannedServiceReplacesDefaultAndReceivesEventsFromRequests() {
        var context = IntegrationTestContext.builder().withBasePackageClass(OrderController.class).build();
        assertThat(context.getOptionalSingleton(DefaultReceipt.class)).isEmpty();
        assertThat(context.invokeBackend("GET", "/receipt").getResponseText()).isEqualTo("Order 1");
        assertThat(context.invokeBackend("GET", "/receipt").getResponseText()).isEqualTo("Order 2");
    }

    interface Receipt {
        String current();
    }

    @DefaultComponent
    static class DefaultReceipt implements Receipt {
        public String current() {
            return "unavailable";
        }
    }

    record Label(String text) {}
    record OrderPlaced() {}

    @Component
    static class Configuration {
        @Value("receipt.label")
        String label;

        @Bean
        Label receiptLabel() {
            return new Label(label);
        }
    }

    @Service
    static class OrderReceipt implements Receipt {
        @Inject
        private Label label;
        private String prefix;
        private int count;

        @Init
        void initialize() {
            prefix = label.text() + " ";
        }

        @EventListener
        void placed(OrderPlaced event) {
            count++;
        }

        public String current() {
            return prefix + count;
        }
    }

    @Controller
    record OrderController(EventEmitter events, Receipt receipt) {
        @Get("/receipt")
        String placeOrder() {
            events.emitEvent(new OrderPlaced());
            return receipt.current();
        }
    }
}
