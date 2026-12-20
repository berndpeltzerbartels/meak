package dev.meak.context.proxy;

import dev.meak.context.TestContextBuilder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExplicitProxyFactoryTest {

    @Test
    void createsOnlyOneProxyAcrossInitializationAndFinalization() {
        var context = new TestContextBuilder().withBasePackageClass(TestInterface.class).build();
        assertThat(context.getSingletons(TestInterface.class)).hasSize(1);
    }

    @Test
    void registersOnlyTheRequestedInterfaceWithoutScanningItsPackage() {
        var context = dev.meak.context.AppContextBuilder.createInstance()
                .withSingletonClass(TestProxyFactory.class)
                .withSingletonClass(TestInterface.class)
                .build();
        assertThat(context.getSingletons(TestInterface.class)).hasSize(1);
    }

    @Test
    void replacesScannedProxyWithOneTestDouble() {
        var builder = new TestContextBuilder();
        builder.withMock(TestInterface.class);
        var context = builder.withBasePackageClass(TestInterface.class).build();
        assertThat(context.getSingletons(TestInterface.class)).hasSize(1);
        assertThat(context.getSingleton(TestInterface.class).add(1, 2)).isZero();
    }

    @Test
    void ignoresExplicitProxyFactoryWithoutScannedProxyInterfaces() {
        var context = new TestContextBuilder()
                .withSingletonClass(TestProxyFactory.class)
                .build();

        assertThat(context.getSingleton(TestProxyFactory.class)).isNotNull();
    }
}
