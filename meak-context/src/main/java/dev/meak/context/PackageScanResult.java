package dev.meak.context;

import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.HashSet;

@Data
class PackageScanResult {
    private final Annotations annotations;
    private final Collection<Class<?>> annotatedComponentClasses;
    private final Map<Class<ProxyFactory<?>>, Collection<Class<?>>> proxyInterfacesByFactory;

    void registerProxyInterface(Class<?> type) {
        for (var annotation : type.getAnnotations()) {
            var stereotype = annotation.annotationType();
            if (stereotype.isAnnotationPresent(Proxy.class)) {
                annotations.addProxyAnnotation(stereotype);
                proxyInterfacesByFactory.computeIfAbsent(PackageScan.getFactoryClass(stereotype),
                        ignored -> new HashSet<>()).add(type);
            }
        }
    }
}
