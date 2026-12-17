package dev.meak.boot;

import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.http.HttpFrontendHandler;
import dev.meak.server.FrontendService;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MeakBootFrontendHandler implements HttpFrontendHandler {

    private final FrontendService frontendService;

    @Override
    public Optional<String> getRootPageHtml(String path) {
        return Optional.of(frontendService.getRootPageHtml());
    }
}
