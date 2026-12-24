package dev.meak.context;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decides whether MEAK wraps a component in an advice proxy and which interfaces that proxy implements.
 * <p>
 * The runtime ({@code AopProxyFactory}) and the native-image build ({@code AdviceProxyFeature}) use the same rules,
 * so the proxy classes registered at build time match the proxies created at runtime, including the interface order.
 */
public final class AdviceProxies {

    private AdviceProxies() {
    }

    /**
     * Returns the interfaces of the advice proxy for {@code beanClass} in the order MEAK passes them to
     * {@link java.lang.reflect.Proxy}, ending with {@link MeakProxy}. Returns an empty list when the class has no
     * advice or no non-framework interface.
     */
    public static List<Class<?>> proxyInterfaces(Class<?> beanClass) {
        var interfaces = applicationInterfaces(beanClass);
        if (interfaces.isEmpty() || !hasAdvice(beanClass, interfaces)) {
            return List.of();
        }
        var result = new ArrayList<Class<?>>(interfaces);
        result.add(MeakProxy.class);
        return List.copyOf(result);
    }

    /** Non-framework interfaces of the class hierarchy, each followed by its super interfaces. */
    static Set<Class<?>> applicationInterfaces(Class<?> beanClass) {
        var interfaces = new LinkedHashSet<Class<?>>();
        Class<?> current = beanClass;
        while (current != null && !current.equals(Object.class)) {
            for (Class<?> interf : current.getInterfaces()) {
                collectProxyInterface(interf, interfaces);
            }
            current = current.getSuperclass();
        }
        return interfaces;
    }

    private static void collectProxyInterface(Class<?> interf, Set<Class<?>> interfaces) {
        if (isFrameworkMarkerInterface(interf)) {
            return;
        }
        interfaces.add(interf);
        for (Class<?> parent : interf.getInterfaces()) {
            collectProxyInterface(parent, interfaces);
        }
    }

    private static boolean isFrameworkMarkerInterface(Class<?> interf) {
        String packageName = Optional.ofNullable(interf.getPackage()).map(Package::getName).orElse("");
        return packageName.startsWith("java.")
                || packageName.startsWith("javax.")
                || packageName.startsWith("jakarta.")
                || packageName.startsWith("groovy.")
                || packageName.startsWith("kotlin.")
                || interf.equals(AutoCloseable.class);
    }

    private record Signature(String name, List<Class<?>> parameters) {}

    // Match MethodUtils.allMethods without initializing its static fields during image generation.
    // As on the JVM, an override replaces the inherited method, including its annotations.
    static Collection<Method> effectiveMethods(Class<?> beanClass) {
        var methods = new HashMap<Signature, Method>();
        var hierarchy = new ArrayList<Class<?>>();
        for (Class<?> c = beanClass; c != null && c != Object.class; c = c.getSuperclass()) {
            hierarchy.add(c);
        }
        for (int i = hierarchy.size() - 1; i >= 0; i--) {
            for (Method method : hierarchy.get(i).getDeclaredMethods()) {
                methods.put(new Signature(method.getName(), List.of(method.getParameterTypes())), method);
            }
        }
        return methods.values();
    }

    static boolean hasAdvice(Class<?> beanClass, Set<Class<?>> interfaces) {
        if (!adviceAnnotations(beanClass.getAnnotations()).isEmpty()) {
            return true;
        }
        for (Method method : effectiveMethods(beanClass)) {
            if (!adviceAnnotations(method.getAnnotations()).isEmpty()) {
                return true;
            }
        }
        for (Class<?> interf : interfaces) {
            if (!adviceAnnotations(interf.getAnnotations()).isEmpty()) {
                return true;
            }
            for (Method method : interf.getMethods()) {
                if (!adviceAnnotations(method.getAnnotations()).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    static List<Annotation> adviceAnnotations(Annotation[] annotations) {
        return Arrays.stream(annotations)
                .filter(annotation -> annotation.annotationType().isAnnotationPresent(UseAdvice.class))
                .toList();
    }
}
