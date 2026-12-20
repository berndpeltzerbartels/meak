package dev.meak.context;

import lombok.extern.slf4j.Slf4j;
import dev.meak.utils.lang.ClassUtils;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
public class AppContextBuilderImpl implements AppContextBuilder {

    private final Map<Class<?>, Object> overrides = new LinkedHashMap<>();

    private boolean strictFields;

    /** Require exactly one actual value for every single-valued injection field. */
    public AppContextBuilderImpl withStrictFields() {
        strictFields = true;
        return this;
    }

    /** Supply one replacement for a declared type, or provide it if absent. */
    public AppContextBuilderImpl withOverride(Class<?> type, Object replacement) {
        if (!type.isInstance(replacement)) {
            throw new IllegalArgumentException("Expected an instance of " + type.getName());
        }
        if (overrides.putIfAbsent(type, replacement) != null) {
            throw new IllegalArgumentException("Duplicate override for " + type.getName());
        }
        return this;
    }

    private final Set<Class<?>> proxyInterfaces = new HashSet<>();
    private final Set<Class<?>> singletonClasses = new HashSet<>();
    private final Set<Object> singletons = new HashSet<>();
    private final Set<Class<? extends Annotation>> componentAnnotations = new HashSet<>();
    private final Set<Class<? extends Annotation>> dependencyFieldAnnotations = new HashSet<>();
    private final Set<Class<? extends Annotation>> initAnnotation = new HashSet<>();
    private final Set<Class<? extends Annotation>> beanMethodAnnotations = new HashSet<>();
    private final Set<String> packagesToScan = new HashSet<>();

    @Override
    public AppContextBuilder withSingletonClass(Class<?> clazz) {
        if (clazz.isInterface()) {
            if (java.util.Arrays.stream(clazz.getAnnotations())
                    .anyMatch(a -> a.annotationType().isAnnotationPresent(Proxy.class))) {
                proxyInterfaces.add(clazz);
                return this;
            }
            log.warn("Ignoring interface {} - interfaces cannot be instantiated", clazz.getName());
            return this;
        }
        singletonClasses.add(clazz);
        return this;
    }

    @Override
    public AppContextBuilder withSingletonClass(String clazz) {
        return withSingletonClass(ClassUtils.classForName(clazz));
    }

    @Override
    public AppContextBuilder withBasePackageClass(Class<?> basePackageCLass) {
        return withPackage(basePackageCLass.getPackageName());
    }

    @Override
    public AppContextBuilder withSingletonClasses(Class<?>... classes) {
        for (Class<?> clazz : classes) {
            withSingletonClass(clazz);
        }
        return this;
    }

    @Override
    public AppContextBuilder withSingleton(Object bean) {
        if (bean instanceof Class) {
            withSingletonClass((Class<?>) bean);
        } else {
            singletons.add(bean);
        }
        return this;
    }

    @Override
    public AppContextBuilder withPackage(String pack) {
        packagesToScan.add(pack);
        return this;
    }

    @Override
    public AppContextBuilder withComponentAnnotation(Class<? extends Annotation> componentAnnotation) {
        this.componentAnnotations.add(componentAnnotation);
        return this;
    }

    @Override
    public AppContextBuilder withDependencyFieldAnnotation(Class<? extends Annotation> dependencyFieldAnnotation) {
        this.dependencyFieldAnnotations.add(dependencyFieldAnnotation);
        return this;
    }

    @Override
    public AppContextBuilder withBeanInitAnnotation(Class<? extends Annotation> beanInitAnnotation) {
        this.initAnnotation.add(beanInitAnnotation);
        return this;
    }

    @Override
    public AppContextBuilder withBeanMethodAnnotation(Class<? extends Annotation> beanMethodAnnotation) {
        this.beanMethodAnnotations.add(beanMethodAnnotation);
        return this;
    }

    @Override
    public AppContext build() {
        var scanResult = scanResult(annotations());
        proxyInterfaces.forEach(scanResult::registerProxyInterface);
        var contextFactory = new AppContextFactory(new ArrayList<>(singletons), singletonClasses.toArray(Class[]::new), scanResult, overrides);
        return contextFactory.createContext(strictFields);
    }

    protected PackageScanResult scanResult(Annotations annotations) {
        var packageScan = new PackageScan(packagesToScan, annotations);
        return packageScan.doScan();
    }


    private Annotations annotations() {
        var annotations = new Annotations()
                .addComponentClassAnnotation(Component.class)
                .addComponentClassAnnotation(Service.class)
                .addComponentClassAnnotation(DefaultComponent.class)
                .addDependencyFieldAnnotation(Inject.class)
                .addInitAnnotation(Init.class)
                .addBeanMethodAnnotation(Bean.class)
                .setEventListenerAnnotation(EventListener.class);
        annotations.addComponentClassAnnotations(componentAnnotations);
        annotations.addDependencyFieldAnnotations(dependencyFieldAnnotations);
        annotations.addInitAnnotations(initAnnotation);
        annotations.addBeanMethodAnnotations(beanMethodAnnotations);
        return annotations;
    }

    private void validate() {
        if (componentAnnotations.isEmpty()) {
            throw new IllegalStateException("method withComponentAnnotation(Class) was never called, so no annotations to identify a component, e.g. @Component, @Service etc. is registrated");
        }
    }

}
