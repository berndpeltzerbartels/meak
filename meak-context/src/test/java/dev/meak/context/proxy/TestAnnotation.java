package dev.meak.context.proxy;

import dev.meak.context.Proxy;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Proxy(factory = TestProxyFactory.class)
public @interface TestAnnotation {
}
