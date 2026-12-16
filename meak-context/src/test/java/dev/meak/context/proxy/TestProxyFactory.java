package dev.meak.context.proxy;

import dev.meak.context.ProxyFactory;
import dev.meak.context.Component;

import java.lang.reflect.Proxy;


@Component
class TestProxyFactory implements ProxyFactory<TestInterface> {

    @Override
    public TestInterface createProxy(Class<TestInterface> interf) {
        return (TestInterface) Proxy.newProxyInstance(interf.getClassLoader(), new Class[]{TestInterface.class}, new TestInvocationHandler());
    }
}
