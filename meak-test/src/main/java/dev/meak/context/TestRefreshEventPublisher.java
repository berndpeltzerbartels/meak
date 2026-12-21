package dev.meak.context;

import dev.meak.RefreshEvent;
import dev.meak.RefreshTarget;
import dev.meak.auth.UserAccount;
import dev.meak.RefreshEventPublisher;

import java.util.function.Supplier;

/**
 * Test implementation of {@link RefreshEventPublisher} for integration tests.
 *
 * <p>Instead of opening a real network transport, this publisher triggers the
 * active JS-side push simulation directly.
 */
public class TestRefreshEventPublisher implements RefreshEventPublisher, PushEventSimulatorAware {

    private record Recipient(PushEventSimulator simulator, UserAccount account, Supplier<String> clientId) {
        boolean matches(RefreshTarget target) {
            return switch (target.getType()) {
                case ALL -> true;
                case ALL_USERS -> account != null;
                case USER -> account != null && target.getValues().contains(account.getUserId());
                case CLIENT -> clientId.get() != null && target.getValues().contains(clientId.get());
            };
        }
    }

    private final java.util.List<Recipient> simulators = new java.util.ArrayList<>();

    @Override
    public void setPushEventSimulator(PushEventSimulator simulator) {
        register(simulator, null, () -> null);
    }

    void register(PushEventSimulator simulator, UserAccount account, Supplier<String> clientId) {
        synchronized (IntegrationTestContext.SYNC_LOCK) {
            simulators.add(new Recipient(simulator, account, clientId));
        }
    }

    @Override
    public void publish(RefreshEvent refreshEvent) {
        synchronized (IntegrationTestContext.SYNC_LOCK) {
            assertSimulatorPresent();
            // A controller called by JavaScript must return before the refresh can reenter it.
            simulators.stream()
                    .filter(recipient -> refreshEvent.getTargets().stream().anyMatch(recipient::matches))
                    .forEach(recipient -> PolyglotPromises.afterJavascript(
                            () -> recipient.simulator().simulatePushEvent(refreshEvent.getEventKey())));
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
