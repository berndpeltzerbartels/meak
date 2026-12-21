package dev.meak.plugin;

import dev.meak.tooling.NativeRunner;
import java.io.IOException;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

public class MeakGenerateNativeRunnerTask extends DefaultTask {

    private final ConfigurableFileCollection sourceFiles = getProject().files();
    private final DirectoryProperty outputDirectory = getProject().getObjects().directoryProperty();
    private final Property<String> nativeRuntimePackage = getProject().getObjects().property(String.class);
    private final Property<String> applicationAnnotationName = getProject().getObjects().property(String.class);
    private final Property<String> fullyQualifiedApplicationAnnotationName = getProject().getObjects().property(String.class);

    public MeakGenerateNativeRunnerTask() {
        nativeRuntimePackage.convention("dev.meak.boot.nativeimage");
        applicationAnnotationName.convention("MeakBootApplication");
        fullyQualifiedApplicationAnnotationName.convention("dev.meak.boot.MeakBootApplication");
    }

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public ConfigurableFileCollection getSourceFiles() {
        return sourceFiles;
    }

    @OutputDirectory
    public DirectoryProperty getOutputDirectory() {
        return outputDirectory;
    }

    @Input
    public Property<String> getNativeRuntimePackage() {
        return nativeRuntimePackage;
    }

    @Input
    public Property<String> getApplicationAnnotationName() {
        return applicationAnnotationName;
    }

    @Input
    public Property<String> getFullyQualifiedApplicationAnnotationName() {
        return fullyQualifiedApplicationAnnotationName;
    }

    @TaskAction
    public void generate() throws IOException {
        var outputDir = outputDirectory.get().getAsFile();
        getProject().delete(outputDir);
        new NativeRunner(sourceFiles.getFiles(),
                nativeRuntimePackage.get(),
                applicationAnnotationName.get(),
                fullyQualifiedApplicationAnnotationName.get()).generate(outputDir);
    }
}
