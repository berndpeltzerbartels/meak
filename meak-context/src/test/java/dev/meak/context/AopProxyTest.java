package dev.meak.context;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.*;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;
import static org.junit.jupiter.api.Assertions.*;

class AopProxyTest {

    @Test
    void concurrentFirstCallsShareOneAdviceInstance() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        var barrier = new CyclicBarrier(8);
        try {
            var service = AppContext.builder().withSingletonClasses(ConcurrentServiceImpl.class)
                    .build().getSingleton(ConcurrentService.class);
            Callable<Object> request = () -> {
                barrier.await(5, TimeUnit.SECONDS);
                return service.advice();
            };
            var results = pool.invokeAll(java.util.Collections.nCopies(8, request), 10, TimeUnit.SECONDS);
            Object instance = results.get(0).get();
            assertInstanceOf(IdentityAdvice.class, instance);
            for (var result : results) assertSame(instance, result.get());
        } finally {
            pool.shutdownNow();
        }
    }

    interface ConcurrentService {
        @Identity Object advice();
    }

    static class ConcurrentServiceImpl implements ConcurrentService {
        public Object advice() { return null; }
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(METHOD)
    @UseAdvice(IdentityAdvice.class)
    @interface Identity {}

    static class IdentityAdvice implements Advice {
        public Object around(AdviceInvocation invocation) { return this; }
    }


    @Test
    void injectsAopProxyForInterfaceConsumer() {
        CountingAdvice.invocations = 0;

        AppContext context = AppContext.builder()
                .withSingletonClasses(Consumer.class, GreetingServiceImpl.class)
                .build();
        Consumer consumer = context.getSingleton(Consumer.class);

        String greeting = consumer.greetingService.greet("Bernd");

        assertEquals("[Hello Bernd]", greeting);
        assertEquals(1, CountingAdvice.invocations);
        assertTrue(consumer.greetingService instanceof MeakProxy);
        assertInstanceOf(GreetingServiceImpl.class, ((MeakProxy) consumer.greetingService).meakTarget());
    }

    @Test
    void nativeImageRegistrationUsesTheInterfacesOfTheRuntimeProxy() {
        AppContext context = AppContext.builder()
                .withSingletonClasses(Consumer.class, GreetingServiceImpl.class)
                .build();
        Object proxy = context.getSingleton(Consumer.class).greetingService;

        assertEquals(java.util.List.of(proxy.getClass().getInterfaces()),
                AdviceProxies.proxyInterfaces(GreetingServiceImpl.class));
        assertEquals(java.util.List.of(GreetingService.class, MeakProxy.class),
                AdviceProxies.proxyInterfaces(GreetingServiceImpl.class));
        assertTrue(AdviceProxies.proxyInterfaces(Consumer.class).isEmpty());
    }

    @Test
    void createsAopProxyForBeanMethodReturnValue() {
        CountingAdvice.invocations = 0;

        AppContext context = AppContext.builder()
                .withSingletonClasses(BeanConsumer.class, BeanConfiguration.class)
                .build();
        BeanConsumer consumer = context.getSingleton(BeanConsumer.class);

        String greeting = consumer.greetingService.greet("MEAK");

        assertEquals("[Hello MEAK]", greeting);
        assertEquals(1, CountingAdvice.invocations);
        assertTrue(consumer.greetingService instanceof MeakProxy);
    }

    @Test
    void proxiedClassKeepsConstructorInjectionOnTarget() {
        CountingAdvice.invocations = 0;

        AppContext context = AppContext.builder()
                .withSingletonClasses(Consumer.class, GreetingServiceWithConstructorInjection.class, GreetingPrefix.class)
                .build();
        Consumer consumer = context.getSingleton(Consumer.class);

        String greeting = consumer.greetingService.greet("Constructor");

        assertEquals("[Hi Constructor]", greeting);
        assertEquals(1, CountingAdvice.invocations);
        assertTrue(consumer.greetingService instanceof MeakProxy);
    }

    @Test
    void aopProxyCanBeConstructorDependency() {
        CountingAdvice.invocations = 0;

        AppContext context = AppContext.builder()
                .withSingletonClasses(ConstructorConsumer.class, GreetingServiceImpl.class)
                .build();
        ConstructorConsumer consumer = context.getSingleton(ConstructorConsumer.class);

        String greeting = consumer.greet("Dependency");

        assertEquals("[Hello Dependency]", greeting);
        assertEquals(1, CountingAdvice.invocations);
        assertTrue(consumer.greetingService instanceof MeakProxy);
    }

    @Test
    void classLevelAdviceAppliesToInterfaceMethods() {
        CountingAdvice.invocations = 0;

        AppContext context = AppContext.builder()
                .withSingletonClasses(ClassLevelConsumer.class, ClassLevelGreetingServiceImpl.class)
                .build();
        ClassLevelConsumer consumer = context.getSingleton(ClassLevelConsumer.class);

        assertEquals("[Hello Class]", consumer.greetingService.greet("Class"));
        assertEquals("[Bye Class]", consumer.greetingService.farewell("Class"));
        assertEquals(2, CountingAdvice.invocations);
    }

    @Test
    void failsWhenAdviceMethodHasNoInterface() {
        AppContextException exception = assertThrows(AppContextException.class, () -> AppContext.builder()
                .withSingletonClass(AdvisedClassWithoutInterface.class)
                .build());

        assertTrue(exception.getMessage().contains("needs at least one non-framework interface"));
    }

    @Test
    void failsWhenAdvisedMethodIsNotDeclaredOnInterface() {
        AppContextException exception = assertThrows(AppContextException.class, () -> AppContext.builder()
                .withSingletonClass(PartiallyAdvisedServiceImpl.class)
                .build());

        assertTrue(exception.getMessage().contains("is not declared by any non-framework interface"));
    }

    @Test
    void failsWhenClassLevelAdviceHasNoInterface() {
        AppContextException exception = assertThrows(AppContextException.class, () -> AppContext.builder()
                .withSingletonClass(ClassLevelAdviceWithoutInterface.class)
                .build());

        assertTrue(exception.getMessage().contains("needs at least one non-framework interface"));
    }

    @Test
    void overrideWithoutAdviceDoesNotInheritMethodAdvice() {
        var context = AppContext.builder()
                .withSingletonClasses(Consumer.class, PlainGreeting.class)
                .build();
        assertInstanceOf(PlainGreeting.class, context.getSingleton(Consumer.class).greetingService);
        assertTrue(AdviceProxies.proxyInterfaces(PlainGreeting.class).isEmpty());
    }

    static class PlainGreeting extends GreetingServiceImpl {
        @Override
        public String greet(String name) {
            return name;
        }
    }

    static class Consumer {
        @Inject
        GreetingService greetingService;
    }

    static class ConstructorConsumer {
        private final GreetingService greetingService;

        ConstructorConsumer(GreetingService greetingService) {
            this.greetingService = greetingService;
        }

        String greet(String name) {
            return greetingService.greet(name);
        }
    }

    static class BeanConsumer {
        @Inject
        GreetingService greetingService;
    }

    static class BeanConfiguration {
        @Bean
        GreetingService greetingService() {
            return new GreetingServiceImpl();
        }
    }

    interface GreetingService {
        String greet(String name);
    }

    static class GreetingServiceImpl implements GreetingService {
        @Counted
        public String greet(String name) {
            return "Hello " + name;
        }
    }

    static class GreetingServiceWithConstructorInjection implements GreetingService {
        private final GreetingPrefix prefix;

        GreetingServiceWithConstructorInjection(GreetingPrefix prefix) {
            this.prefix = prefix;
        }

        @Counted
        public String greet(String name) {
            return prefix.value + " " + name;
        }
    }

    static class GreetingPrefix {
        private final String value = "Hi";
    }

    static class ClassLevelConsumer {
        @Inject
        ClassLevelGreetingService greetingService;
    }

    interface ClassLevelGreetingService {
        String greet(String name);

        String farewell(String name);
    }

    @Counted
    static class ClassLevelGreetingServiceImpl implements ClassLevelGreetingService {

        @Override
        public String greet(String name) {
            return "Hello " + name;
        }

        @Override
        public String farewell(String name) {
            return "Bye " + name;
        }
    }

    static class AdvisedClassWithoutInterface {
        @Counted
        public String run() {
            return "ignored";
        }
    }

    interface PartialService {
        String visible();
    }

    static class PartiallyAdvisedServiceImpl implements PartialService {

        @Override
        public String visible() {
            return "visible";
        }

        @Counted
        public String hidden() {
            return "hidden";
        }
    }

    @Counted
    static class ClassLevelAdviceWithoutInterface {
        public String run() {
            return "ignored";
        }
    }

    @UseAdvice(CountingAdvice.class)
    @Target({TYPE, METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Counted {
    }

    public static class CountingAdvice implements Advice {
        static int invocations;

        @Override
        public Object around(AdviceInvocation invocation) throws Throwable {
            invocations++;
            return "[" + invocation.proceed() + "]";
        }
    }
}
