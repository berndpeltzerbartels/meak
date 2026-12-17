package dev.meak.boot;

import dev.meak.context.AppContext;
import dev.meak.http.netty.NettyServer;

public class MeakBootRunner {

    private static final String NATIVE_IMAGE_PROPERTY = "org.graalvm.nativeimage.imagecode";

    public static void run(Class<?> applicationCLass, String[] args) {
        rejectNativeImageRuntime();
        var springCompatibility = new SpringCompatibility();
        var builder = AppContext.builder()
                .withComponentAnnotations(springCompatibility.getSpringComponentAnnotationsInClassPath().toList())
                .withBeanInitAnnotations(springCompatibility.getSpringInitAnnotationsInClassPath().toList())
                .withDependencyFieldAnnotations(springCompatibility.getSpringDependencyInjectionAnnotationsInClassPath().toList())
                .withPackage(applicationCLass.getPackage().getName())
                .withMeak();
        springCompatibility.getSpringBeanMethodAnnotationInClassPath().ifPresent(builder::withBeanMethodAnnotation);
        
        var context = builder.build();
        NettyServer server = context.getSingleton(NettyServer.class);
        if (args != null && args.length > 0) {
            try {
                int port = Integer.parseInt(args[0]);
                server.setPort(port);
            } catch (NumberFormatException ignored) {
                throw new RuntimeException("Invalid port number: " + args[0]);
            }
        }
        System.out.println("Starting server on port " + server.getPort());
        try {
            server.start();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    static void rejectNativeImageRuntime() {
        if (System.getProperty(NATIVE_IMAGE_PROPERTY) != null) {
            throw new IllegalStateException("MeakBootRunner is the JVM runner and must not be used inside a GraalVM "
                    + "native image. Add meak-boot-native and build the application with the MEAK Gradle plugin "
                    + "native tasks so the generated dev.meak.boot.nativeimage.NativeApp is used.");
        }
    }
}

    
