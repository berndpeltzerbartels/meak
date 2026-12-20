package fixtures;

import dev.meak.RefreshEventPublisher;
import dev.meak.boot.test.MeakTest;
import dev.meak.context.Inject;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.Mock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;

@MeakTest(MockRefreshPublisherTest.Orders.class)
class MockRefreshPublisherTest {
    record Orders(RefreshEventPublisher events) {
        void saved() {
            events.publishToAll("orders-changed");
        }
    }

    @Mock RefreshEventPublisher events;
    @Inject Orders orders;

    @Test
    void replacesPublisherWithoutRemovingTheBrowserTransport(IntegrationTestContext context) {
        assertSame(events, context.getSingleton(RefreshEventPublisher.class));
        orders.saved();
        verify(events).publishToAll("orders-changed");
    }
}
