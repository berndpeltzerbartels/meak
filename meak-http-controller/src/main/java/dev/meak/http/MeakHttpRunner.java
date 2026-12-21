package dev.meak.http;

import dev.meak.context.AppContext;
import dev.meak.http.netty.NettyServer;

public class MeakHttpRunner {

    private static final String NATIVE_IMAGE_PROPERTY = "org.graalvm.nativeimage.imagecode";

    private MeakHttpRunner() {
    }

    public static void run(Class<?> applicationClass, String[] args) {
        rejectNativeImageRuntime();
        var context = AppContext.builder()
                .withPackage(applicationClass.getPackage().getName())
                .withMeak()
                .build();
        NettyServer server = context.getSingleton(NettyServer.class);
        server.configurePort(args);
        System.out.println("Starting server on port " + server.getPort());
        try {
            server.start();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    static void rejectNativeImageRuntime() {
        if (System.getProperty(NATIVE_IMAGE_PROPERTY) != null) {
            throw new IllegalStateException("MeakHttpRunner is the JVM runner and must not be used inside a GraalVM "
                    + "native image.");
        }
    }
}
