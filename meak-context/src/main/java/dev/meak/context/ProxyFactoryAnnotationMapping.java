package dev.meak.context;

import lombok.Data;

@Data
class ProxyFactoryAnnotationMapping {
    private final Class<?> annotation;
    private final Class<?> proxyFactory;
}
