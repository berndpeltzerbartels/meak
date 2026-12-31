package dev.meak.context;

import dev.meak.http.TestSseEndpoint;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

class TestContextApiTest {
    @Test
    void meakApiScanIncludesFrameworkComponents() {
        var builder = new TestContextBuilder().withMeakApi();
        var components = builder.scanResult(new Annotations().addComponentClassAnnotation(Component.class));
        assertThat(components.getAnnotatedComponentClasses()).contains(TestSseEndpoint.class);
    }

    record Job(Runnable work, StringBuilder log) {}

    @Test
    void builderAcceptsBothMockTypesAndExistingInstances() {
        var log = new StringBuilder();
        var context = new TestContextBuilder()
                .withMocks(Runnable.class, log)
                .withSingleton(Job.class)
                .build();
        var job = context.getSingleton(Job.class);
        assertThat(job.log()).isSameAs(log);
        job.work().run();
        verify(context.getSingleton(Runnable.class)).run();
    }

    @Test
    void manualPushSimulatorReceivesOnlyAnonymousBroadcasts() {
        var publisher = new TestRefreshEventPublisher();
        assertThatThrownBy(() -> publisher.publishToAll("early")).isInstanceOf(IllegalStateException.class);
        var received = new ArrayList<String>();
        publisher.setPushEventSimulator(received::add);
        publisher.publishToAllUsers("private");
        publisher.publishToAll("news");
        assertThat(received).containsExactly("news");
    }

    @Test
    void repeatedHeadersKeepTheirOrderAcrossCaseVariants() {
        var response = JavascriptResponse.builder().headers(new HashMap<>()).build();
        response.addResponseHeader("X-Tag", "one");
        response.addResponseHeader("x-tag", "two");
        assertThat(response.getResponseHeader("X-tag")).isEqualTo("one");
        assertThat(response.getAllResponseHeaders()).isEqualTo("X-TAG: one\r\nX-TAG: two");
    }
}
