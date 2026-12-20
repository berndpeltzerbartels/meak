package dev.meak.server;

import dev.meak.RefreshEvent;
import dev.meak.RefreshEventPublisher;
import dev.meak.context.DefaultComponent;

/** Keep the subscription service available when an application replaces the publisher. */
@DefaultComponent
public class SseRefreshEventPublisher implements RefreshEventPublisher {
    private final SseService service;

    public SseRefreshEventPublisher(SseService service) {
        this.service = service;
    }

    @Override
    public void publish(RefreshEvent event) {
        service.publish(event);
    }
}
