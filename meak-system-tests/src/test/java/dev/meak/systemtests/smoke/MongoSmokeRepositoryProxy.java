package dev.meak.systemtests.smoke;

import dev.meak.context.Proxy;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Proxy(factoryName = "dev.meak.mongodb.MongoRepositoryProxyFactory")
@interface MongoSmokeRepositoryProxy {
}
