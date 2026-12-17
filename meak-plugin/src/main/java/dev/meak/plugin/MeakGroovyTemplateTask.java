package dev.meak.plugin;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.compile.GroovyCompile;
import org.gradle.process.CommandLineArgumentProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public abstract class MeakGroovyTemplateTask extends GroovyCompile {

    private final Property<String> processorFqcn = getProject().getObjects().property(String.class);
    private final DirectoryProperty outputDir = getProject().getObjects().directoryProperty();
    private final ConfigurableFileCollection templateSources = getProject().files();

    public MeakGroovyTemplateTask() {
        getDestinationDirectory().set(getProject().getLayout().getBuildDirectory().dir("tmp/meak-groovy-templates-classes"));
        getGroovyOptions().setJavaAnnotationProcessing(true);

        getOptions().getCompilerArgumentProviders().add(new CommandLineArgumentProvider() {
            @Override
            public Iterable<String> asArguments() {
                File out = outputDir.get().getAsFile();
                if (!out.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    out.mkdirs();
                }
                List<String> args = new ArrayList<>(4);
                args.add("-processor");
                args.add(getProcessorFqcn().get());
                args.add("-Ameak.outputDir=" + out.getAbsolutePath());
                args.add("-Ameak.templateSourceDirs=" + templateSources.getAsPath());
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

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public ConfigurableFileCollection getTemplateSources() {
        return templateSources;
    }
}
