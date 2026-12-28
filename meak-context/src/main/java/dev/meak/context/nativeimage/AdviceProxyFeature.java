package dev.meak.context.nativeimage;

import dev.meak.context.AdviceProxies;
import dev.meak.context.Bean;
import org.graalvm.nativeimage.hosted.Feature;
import org.graalvm.nativeimage.hosted.RuntimeProxyCreation;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Registers the advice proxies MEAK creates at runtime (for example for {@code @Transactional}) with GraalVM.
 * <p>
 * Native images can only create {@link java.lang.reflect.Proxy} classes that are known at build time. This feature
 * reads the class catalogs the MEAK build writes to {@value #CLASS_CATALOGS}, loads each class without initializing
 * it, applies the same rules as the runtime ({@link AdviceProxies}) and registers each proxy with its exact interface
 * order. For {@link Bean} methods it registers proxies for every reachable implementation of the declared return type.
 * The native image picks the feature up from {@code META-INF/native-image}; on the JVM it is never loaded.
 */
public final class AdviceProxyFeature implements Feature {

    static final String CLASS_CATALOGS = "META-INF/meak/native/classes/";

    private final Set<List<Class<?>>> registered = new HashSet<>();
    private final Function<Class<?>, List<Class<?>>> proxyInterfaces;
    private final Consumer<Class<?>[]> proxyRegistration;

    public AdviceProxyFeature() {
        this(AdviceProxies::proxyInterfaces, RuntimeProxyCreation::register);
    }

    AdviceProxyFeature(Function<Class<?>, List<Class<?>>> proxyInterfaces, Consumer<Class<?>[]> proxyRegistration) {
        this.proxyInterfaces = proxyInterfaces;
        this.proxyRegistration = proxyRegistration;
    }

    @Override
    public String getDescription() {
        return "Registers MEAK advice proxies";
    }

    @Override
    public void beforeAnalysis(BeforeAnalysisAccess access) {
        for (String className : catalogClassNames(access.getApplicationClassPath())) {
            var type = access.findClassByName(className);
            if (type == null) {
                continue;
            }
            tolerateMissingClasses(className, () -> {
                register(type);
                for (Method method : type.getDeclaredMethods()) {
                    Class<?> returnType = method.getReturnType();
                    if (method.isAnnotationPresent(Bean.class) && !returnType.isPrimitive()) {
                        register(returnType);
                        // A handler for Object would analyze every reachable class of the image.
                        if (returnType != Object.class) {
                            access.registerSubtypeReachabilityHandler((duringAnalysis, subtype) -> registerReachableSubtype(subtype),
                                    returnType);
                        }
                    }
                }
            });
        }
    }

    /** Called by GraalVM during analysis, outside the catalog loop's error handling. */
    void registerReachableSubtype(Class<?> subtype) {
        tolerateMissingClasses(subtype.getName(), () -> register(subtype));
    }

    private static void tolerateMissingClasses(String className, Runnable analysis) {
        try {
            analysis.run();
        } catch (NoClassDefFoundError e) {
            // Optional dependencies may be absent. Other linkage errors must fail the build.
            System.err.println("MEAK: incomplete advice proxy analysis for " + className
                    + " (missing class: " + e.getMessage() + ")");
        }
    }

    private synchronized void register(Class<?> beanClass) {
        if (beanClass.isInterface() || Modifier.isAbstract(beanClass.getModifiers())) {
            return;
        }
        var interfaces = proxyInterfaces.apply(beanClass);
        if (!interfaces.isEmpty() && registered.add(interfaces)) {
            proxyRegistration.accept(interfaces.toArray(Class[]::new));
        }
    }

    static Set<String> catalogClassNames(List<Path> classPath) {
        var names = new LinkedHashSet<String>();
        for (Path entry : classPath) {
            try {
                if (Files.isDirectory(entry)) {
                    var catalogs = entry.resolve(CLASS_CATALOGS);
                    if (Files.isDirectory(catalogs)) {
                        try (Stream<Path> files = Files.list(catalogs)) {
                            for (Path file : files.filter(f -> f.toString().endsWith(".txt")).sorted().toList()) {
                                addLines(Files.newInputStream(file), names);
                            }
                        }
                    }
                } else if (Files.isRegularFile(entry) && entry.toString().endsWith(".jar")) {
                    try (var jar = new JarFile(entry.toFile())) {
                        for (var jarEntry : jar.stream()
                                .filter(e -> e.getName().startsWith(CLASS_CATALOGS) && e.getName().endsWith(".txt"))
                                .toList()) {
                            addLines(jar.getInputStream(jarEntry), names);
                        }
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Can not read MEAK class catalogs from " + entry, e);
            }
        }
        return names;
    }

    private static void addLines(InputStream in, Set<String> names) throws IOException {
        try (in) {
            new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(String::strip)
                    .filter(line -> !line.isEmpty())
                    .forEach(names::add);
        }
    }
}
