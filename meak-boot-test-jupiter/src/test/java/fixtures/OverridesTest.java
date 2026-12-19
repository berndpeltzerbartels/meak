package fixtures;

import dev.meak.context.*;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class OverridesTest {
    interface Sender {}
    static class Mail implements Sender {}
    static class Sms implements Sender {}
    record Consumer(Collection<Sender> senders) {}
    static class Factory {
        @Bean Sender create() { return new Mail(); }
    }
    static class ThrowingFactory {
        @Bean Sender create() { throw new AssertionError("Replaced factory invoked"); }
    }

    static class NeedsSender {
        @Inject Sender sender;
    }

    @Test void rejectsMissingOrAmbiguousFields() {
        for (int count : new int[]{0, 2}) {
            var builder = IntegrationTestContext.builder().withSingleton(NeedsSender.class);
            if (count == 2) builder.withSingleton(Mail.class).withSingleton(Sms.class);
            var error = assertThrows(IllegalStateException.class, builder::build);
            assertTrue(error.getMessage().contains("NeedsSender.sender"));
            assertTrue(error.getMessage().contains("found " + count));
        }
    }

    @Test void skipsInterfaceFactory() {
        var sender = mock(Sender.class);
        var context = IntegrationTestContext.builder().withMock(sender)
                .withSingleton(ThrowingFactory.class).build();
        assertSame(sender, context.getSingleton(Sender.class));
    }

    @Test void resolvesConcreteImplementationAfterFactoryInvocation() {
        var mail = mock(Mail.class);
        var context = IntegrationTestContext.builder().withSingleton(Factory.class)
                .withSingleton(Consumer.class).withSingleton(Sms.class).withMock(mail).build();
        var senders = context.getSingleton(Consumer.class).senders();
        assertEquals(2, senders.size());
        assertTrue(senders.contains(mail));
        assertEquals(1, context.getSingletons(Mail.class).size());
    }

    @Test void rejectsAmbiguousTargets() {
        var ex = assertThrows(IllegalStateException.class, () -> IntegrationTestContext.builder()
                .withSingleton(Mail.class).withSingleton(Sms.class).withMock(Sender.class).build());
        assertTrue(ex.getMessage().contains("Ambiguous override"));
    }

    @Test void retainsMultipleInstancesOfSameClass() {
        var context = IntegrationTestContext.builder().withSingleton(new Mail())
                .withSingleton(new Mail()).withSingleton(Consumer.class).build();
        assertEquals(2, context.getSingleton(Consumer.class).senders().size());
    }
}
