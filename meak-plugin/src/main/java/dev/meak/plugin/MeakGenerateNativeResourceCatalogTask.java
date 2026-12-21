package dev.meak.plugin;

import dev.meak.tooling.NativeResourceCatalog;
import java.io.IOException;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

public class MeakGenerateNativeResourceCatalogTask extends DefaultTask {

    private final ConfigurableFileCollection applicationResourceRoots = getProject().files();
    private final ConfigurableFileCollection classpathFiles = getProject().files();
    private final DirectoryProperty outputDirectory = getProject().getObjects().directoryProperty();

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public ConfigurableFileCollection getApplicationResourceRoots() {
        return applicationResourceRoots;
    }

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public ConfigurableFileCollection getClasspathFiles() {
        return classpathFiles;
    }

    @OutputDirectory
    public DirectoryProperty getOutputDirectory() {
        return outputDirectory;
    }

    @TaskAction
    public void generate() throws IOException {
        var outputDir = outputDirectory.get().getAsFile();
        getProject().delete(outputDir);
        new NativeResourceCatalog(applicationResourceRoots.getFiles(),
                classpathFiles.getFiles()).generate(outputDir);
    }
}
