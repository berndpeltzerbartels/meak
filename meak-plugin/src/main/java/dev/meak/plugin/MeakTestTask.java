package dev.meak.plugin;

import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.process.CommandLineArgumentProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs javac with -proc:only to execute the MEAK test processor.
 * Output: src/test/java
 */
public class MeakTestTask extends JavaCompile {

    // Fixed by the plugin; not user-configurable
    private final Property<String> processorFqcn = getProject().getObjects().property(String.class);
    private final DirectoryProperty outputDir = getProject().getObjects().directoryProperty();

    public MeakTestTask() {
        // We do not produce class files; put javac "classes" into a tmp folder
        getDestinationDirectory().set(getProject().getLayout().getBuildDirectory().dir("tmp/meak-tests-classes"));

        // Provide compiler args lazily & correctly
        getOptions().getCompilerArgumentProviders().add(new CommandLineArgumentProvider() {
            @Override
            public Iterable<String> asArguments() {
                File out = outputDir.get().getAsFile();
                if (!out.exists()) { // safe at execution time
                    //noinspection ResultOfMethodCallIgnored
                    out.mkdirs();
                }
                List<String> args = new ArrayList<>(6);
                args.add("-proc:only");
                args.add("-processor");
                args.add(getProcessorFqcn().get());
                args.add("-Ameak.testOutputDir=" + out.getAbsolutePath());
                return args;
            }
        });
    }

    @Internal
    public Property<String> getProcessorFqcn() {
        return processorFqcn;
    }

    @Internal
    public DirectoryProperty getOutputDir() {
        return outputDir;
    }
}
