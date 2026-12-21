package dev.meak.tooling;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

public final class NativeImage {
    private NativeImage() {}

    // GraalVM 21 also matches a candidate path with a trailing slash.
    public static final String NATIVE_RESOURCE_INCLUDE_PATTERN = "(?i)^(?!.*\\.class/?$).*$";

    public static List<String> arguments(Collection<File> files, File reflection, File proxy,
                                         List<String> extra, String main, File outputFile) {
        var classpathFiles = new LinkedHashSet<File>();
        classpathFiles.addAll(files);
        var classpath = classpathFiles.stream()
                .filter(file -> file != null
                        && file.exists()
                        && !file.getName().startsWith("graal-sdk-")
                        && !file.getName().startsWith("svm-")
                        && !file.getName().contains("tinylog"))
                .map(File::getAbsolutePath)
                .reduce((left, right) -> left + File.pathSeparator + right)
                .orElseThrow(() -> new IllegalArgumentException("Native classpath is empty."));

        var nativeImageCommand = new ArrayList<String>();
        nativeImageCommand.add("--no-fallback");
        nativeImageCommand.add("--initialize-at-build-time=org.slf4j");
        nativeImageCommand.add("--initialize-at-run-time=dev.meak.context.ApplicationProperties");
        nativeImageCommand.add("--initialize-at-run-time=org.mariadb.jdbc");
        nativeImageCommand.add("-H:IncludeResources=" + NATIVE_RESOURCE_INCLUDE_PATTERN);
        nativeImageCommand.add("-H:ReflectionConfigurationFiles=" + reflection.getAbsolutePath());
        nativeImageCommand.add("-H:DynamicProxyConfigurationFiles=" + proxy.getAbsolutePath());
        nativeImageCommand.addAll(extra);
        nativeImageCommand.add("-cp");
        nativeImageCommand.add(classpath);
        nativeImageCommand.add(main);
        nativeImageCommand.add(outputFile.getAbsolutePath());

        return nativeImageCommand;
    }
}
