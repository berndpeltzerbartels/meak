package dev.meak.context;

import dev.meak.RefreshEvent;
import dev.meak.RefreshEventPublisher;
import dev.meak.auth.token.UserSecurityService;
import dev.meak.server.SseService;

/**
 * Test implementation of {@link RefreshEventPublisher} for integration tests.
 *
 * <p>Instead of opening a real network transport, this publisher triggers the
 * active JS-side push simulation directly.
 */
public class TestRefreshEventPublisher extends SseService implements PushEventSimulatorAware {

    private final java.util.List<PushEventSimulator> simulators = new java.util.ArrayList<>();

    public TestRefreshEventPublisher(UserSecurityService userSecurityService) {
        super(userSecurityService);
    }

    @Override
    public void setPushEventSimulator(PushEventSimulator simulator) {
        synchronized (IntegrationTestContext.SYNC_LOCK) {
            simulators.add(simulator);
        }
    }

    @Override
    public void publish(RefreshEvent refreshEvent) {
        publishToAll(refreshEvent.getEventKey());
    }

    @Override
    public void publishToAll(String eventKey) {
        synchronized (IntegrationTestContext.SYNC_LOCK) {
            assertSimulatorPresent();
            // A controller called by JavaScript must return before the refresh can reenter it.
            simulators.forEach(simulator -> PolyglotPromises.afterJavascript(() -> simulator.simulatePushEvent(eventKey)));
        }
    }

    private void assertSimulatorPresent() {
        if (simulators.isEmpty()) {
            throw new IllegalStateException(
                    "TestRefreshEventPublisher: PushEventSimulator not set. " +
                            "Build the IntegrationTestContext before publishing refresh events."
            );
        }
    }
}
