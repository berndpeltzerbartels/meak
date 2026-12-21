package dev.meak.boot.test;

import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Inject;
import dev.meak.context.Init;
import dev.meak.context.IntegrationTestContext;
import dev.meak.context.Value;
import dev.meak.test.Captor;
import dev.meak.test.Mock;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MeakTest({MeakTestExtensionTest.RealDependency.class, MeakTestExtensionTest.RealService.class,
        MeakTestExtensionTest.TestConfiguration.class, MeakTestExtensionTest.BeanDependency.class})
class MeakTestExtensionTest {

    private IntegrationTestContext context;

    @MeakTest
    static class IncorrectContextField {
        @Inject IntegrationTestContext context;
    }

    @Test
    void explainsHowToReceiveTheContext() {
        var factory = org.mockito.Mockito.mock(org.junit.jupiter.api.extension.TestInstanceFactoryContext.class);
        org.mockito.Mockito.doReturn(IncorrectContextField.class).when(factory).getTestClass();
        var error = org.junit.jupiter.api.Assertions.assertThrows(
                org.junit.jupiter.api.extension.TestInstantiationException.class,
                () -> new MeakTestExtension().createTestInstance(factory, null));
        org.junit.jupiter.api.Assertions.assertTrue(error.getMessage().contains("Remove @Inject"));
    }

    private boolean initCalled;

    @Mock
    private Dependency dependencyMock;

    @Inject
    private Dependency dependency;

    @Inject
    private ProducedBean producedBean;

    @Inject
    private RealDependency realDependency;

    @Inject
    private RealService realService;

    @Value("app.name")
    private String appName;

    @org.mockito.Mock
    private MockitoDependency mockitoDependencyMock;

    @Inject
    private MockitoDependency mockitoDependency;

    @Captor
    private ArgumentCaptor<String> captor;

    @Init
    void init() {
        initCalled = appName != null;
    }

    @Test
    void createsTestClassThroughMeakContextAndRegistersTestFields(IntegrationTestContext context) {
        assertNotNull(context);
        assertSame(context, this.context);
        assertNotNull(captor);
        assertSame(dependencyMock, dependency);
        assertSame(dependencyMock, context.getSingleton(Dependency.class));
        assertSame(mockitoDependencyMock, mockitoDependency);
        assertSame(realDependency, context.getSingleton(RealDependency.class));
        assertSame(realDependency, realService.realDependency);
        assertSame(realService, context.getSingleton(RealService.class));
        assertSame(producedBean, context.getSingleton(ProducedBean.class));
        assertSame(context.getSingleton(BeanDependency.class), producedBean.dependency);
        assertEquals("TestApp", appName);
        assertTrue(initCalled);
    }

    interface Dependency {
    }

    interface MockitoDependency {
    }

    static class RealDependency {
    }

    static class RealService {
        private final RealDependency realDependency;

        RealService(RealDependency realDependency) {
            this.realDependency = realDependency;
        }
    }

    @Component
    static class TestConfiguration {

        @Bean
        ProducedBean producedBean(BeanDependency dependency) {
            return new ProducedBean(dependency);
        }
    }

    @Component
    static class BeanDependency {
    }

    record ProducedBean(BeanDependency dependency) {
    }
}
