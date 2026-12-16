package dev.meak.context.proxy;

import dev.meak.context.TestContextBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProxyTest {

    @Test
    @DisplayName("Create a proxy and invoke a proxy-method")
    void test() {
        var context = new TestContextBuilder()
                .withPackage("dev.meak.context.proxy")
                .build();

        var proxy = context.getSingleton(TestInterface.class);
        var result = proxy.add(1, 3);

        assertThat(result).isEqualTo(4);
    }
}
