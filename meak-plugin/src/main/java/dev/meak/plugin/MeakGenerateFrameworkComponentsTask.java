package dev.meak.plugin;

import dev.meak.tooling.ComponentGenerator;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileSystemOperations;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import javax.inject.Inject;
import java.io.IOException;

public class MeakGenerateFrameworkComponentsTask extends DefaultTask {
    private final ConfigurableFileCollection sourceFiles = getProject().files();
    private final DirectoryProperty outputDirectory = getProject().getObjects().directoryProperty();
    private final DirectoryProperty registryIndexOutputDirectory = getProject().getObjects().directoryProperty();
    private final Property<String> projectName = getProject().getObjects().property(String.class);
    private final ListProperty<String> componentAnnotationNames = getProject().getObjects().listProperty(String.class);

    public MeakGenerateFrameworkComponentsTask() {
        componentAnnotationNames.convention(ComponentGenerator.DEFAULT_ANNOTATIONS);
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

    @OutputDirectory
    public DirectoryProperty getRegistryIndexOutputDirectory() {
        return registryIndexOutputDirectory;
    }

    @Input
    public Property<String> getProjectName() {
        return projectName;
    }

    @Input
    public ListProperty<String> getComponentAnnotationNames() {
        return componentAnnotationNames;
    }

    // Gradle overrides this getter. Keep the task concrete for existing plugin subclasses.
    @Inject
    protected FileSystemOperations getFileSystemOperations() {
        throw new UnsupportedOperationException("Gradle must inject FileSystemOperations");
    }

    @TaskAction
    public void generate() throws IOException {
        var outputDir = outputDirectory.get().getAsFile();
        var registryIndexOutputDir = registryIndexOutputDirectory.get().getAsFile();
        getFileSystemOperations().delete(spec -> spec.delete(outputDir, registryIndexOutputDir));
        new ComponentGenerator(projectName.get(), componentAnnotationNames.get(), sourceFiles.getFiles())
                .generate(outputDir, registryIndexOutputDir);
    }
}
