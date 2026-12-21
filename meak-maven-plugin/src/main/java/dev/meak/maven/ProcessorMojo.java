package dev.meak.maven;

import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import javax.annotation.processing.Processor;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

abstract class ProcessorMojo extends MeakMojo {
    private void addStubs(List<File> units, String language, String extension, String relative)
            throws IOException, MojoFailureException {
        if (languageSources(language, extension).isEmpty()) return;
        var directory = Path.of(project.getBuild().getDirectory(), relative);
        var stubs = collect(directory, ".java");
        if (stubs.isEmpty()) throw new MojoFailureException("No " + language + " stubs in " + directory
                + ". Bind " + (language.equals("kotlin") ? "kotlin:kapt" : "gmavenplus:generateStubs")
                + " to generate-sources before running MEAK.");
        units.addAll(stubs);
    }

    void process(Processor processor, String... options)
            throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        var units = new ArrayList<>(sources());
        addStubs(units, "kotlin", ".kt", "kaptStubs/compile");
        addStubs(units, "groovy", ".groovy", "generated-sources/groovy-stubs/main");
        if (units.isEmpty()) return;
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new MojoFailureException("Run Maven with a JDK, including javac.");
        var temp = Path.of(project.getBuild().getDirectory(), "meak", "processors");
        Files.createDirectories(temp);
        var args = new ArrayList<>(List.of("-proc:only", "-parameters", "-d", temp.toString(),
                "-classpath", String.join(File.pathSeparator, project.getCompileClasspathElements())));
        args.addAll(List.of(options));
        var release = project.getProperties().getProperty("maven.compiler.release");
        if (release != null) args.addAll(List.of("--release", release));
        var encoding = project.getProperties().getProperty("project.build.sourceEncoding", StandardCharsets.UTF_8.name());
        try (var files = compiler.getStandardFileManager(null, null, java.nio.charset.Charset.forName(encoding))) {
            var task = compiler.getTask(null, files, null, args, null, files.getJavaFileObjectsFromFiles(units));
            task.setProcessors(List.of(processor));
            if (!task.call()) throw new MojoFailureException(processor.getClass().getSimpleName()
                    + " failed in " + project.getBasedir() + ". See compiler diagnostics above.");
        }
    }
}
