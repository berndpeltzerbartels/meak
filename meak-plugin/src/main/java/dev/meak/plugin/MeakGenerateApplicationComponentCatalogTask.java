package dev.meak.plugin;

import dev.meak.tooling.ApplicationComponentCatalog;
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

public class MeakGenerateApplicationComponentCatalogTask extends DefaultTask {

    private final ConfigurableFileCollection registryIndexFiles = getProject().files();
    private final DirectoryProperty outputDirectory = getProject().getObjects().directoryProperty();
    private final Property<String> nativeRuntimePackage = getProject().getObjects().property(String.class);

    public MeakGenerateApplicationComponentCatalogTask() {
        nativeRuntimePackage.convention("dev.meak.boot.nativeimage");
    }

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public ConfigurableFileCollection getRegistryIndexFiles() {
        return registryIndexFiles;
    }

    @OutputDirectory
    public DirectoryProperty getOutputDirectory() {
        return outputDirectory;
    }

    @Input
    public Property<String> getNativeRuntimePackage() {
        return nativeRuntimePackage;
    }

    @TaskAction
    public void generate() throws IOException {
        var outputDir = outputDirectory.get().getAsFile();
        getProject().delete(outputDir);
        new ApplicationComponentCatalog(registryIndexFiles.getFiles(),
                nativeRuntimePackage.get()).generate(outputDir);
    }
}
