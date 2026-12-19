package fixtures.scan;

import dev.meak.boot.test.MeakTest;
import dev.meak.context.Component;
import dev.meak.context.Inject;
import dev.meak.context.IntegrationTestContext;
import dev.meak.test.Mock;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;

@MeakTest(value = ScanTest.Consumer.class, packages = "fixtures.scan", packageClasses = ScanTest.class)
class ScanTest {
    interface Sender {}
    @Component static class Mail implements Sender {
        Mail() { throw new AssertionError("Real service created"); }
    }
    @Component static class Sms implements Sender {}
    record Consumer(Collection<Sender> senders) {}

    @Mock Mail mail;
    @Inject Consumer consumer;
    @Inject Sms sms;

    @Test void replacesOnlySelectedImplementation(IntegrationTestContext context) {
        assertEquals(2, consumer.senders().size());
        assertTrue(consumer.senders().contains(mail));
        assertTrue(consumer.senders().contains(sms));
        assertSame(mail, context.getSingleton(Mail.class));
    }
}
