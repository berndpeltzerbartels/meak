package dev.meak.http;

import lombok.RequiredArgsConstructor;
import dev.meak.context.DefaultComponent;
import dev.meak.context.EventEmitter;
import dev.meak.server.LocalUrlAssignedEvent;
import dev.meak.server.LocalUrlHolder;

@DefaultComponent
@RequiredArgsConstructor
public class DefaultLocalUrlHolder implements LocalUrlHolder {

    private final EventEmitter eventEmitter;
    private String localUrl;

    @Override
    public void setLocalUrl(String localUrl) {
        this.localUrl = localUrl;
        eventEmitter.emitEvent(new LocalUrlAssignedEvent(localUrl));
    }

    @Override
    public String getUrl() {
        if (localUrl == null) {
            throw new IllegalStateException("Local URL is not set");
        }
        return localUrl;
    }

    @Override
    public boolean localUrlIsSet() {
        return localUrl != null;
    }

    @Override
    public boolean isSecure() {
        return localUrl != null && localUrl.startsWith("https://");
    }
}
