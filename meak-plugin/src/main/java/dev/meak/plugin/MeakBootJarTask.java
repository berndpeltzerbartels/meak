package dev.meak.plugin;

import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.file.DuplicatesStrategy;
import org.gradle.api.file.FileCollection;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.bundling.Jar;

import java.util.stream.Collectors;

public abstract class MeakBootJarTask extends Jar {

    private String runnerMainClass = "dev.meak.boot.Runner";
    private String runnerClassPath = "dev/meak/boot/Runner.class";
    private String runnerErrorMessage = "meakJar requires exactly one application class annotated with @MeakBootApplication. "
            + "The annotation processor generates dev.meak.boot.Runner from that class.";

    public MeakBootJarTask() {
        setGroup("meak");
        setDescription("Creates an executable JAR with all dependencies.");
        setDuplicatesStrategy(DuplicatesStrategy.EXCLUDE);

    }

    public void configure(Project project) {
        getManifest().getAttributes().put("Main-Class", runnerMainClass);

        SourceSetContainer sets = project.getExtensions().getByType(SourceSetContainer.class);
        SourceSet main = sets.getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        FileCollection classes = main.getOutput().getClassesDirs();

        doFirst(task -> requireGeneratedRunner(classes));

        from(main.getOutput());

        from(
                project.getConfigurations().getByName("runtimeClasspath")
                        .filter(file -> file.getName().endsWith(".jar"))
                        .getFiles()
                        .stream()
                        .map(project::zipTree)
                        .collect(Collectors.toList())
        );
    }

    private void requireGeneratedRunner(FileCollection classes) {
        boolean runnerExists = classes.getFiles().stream()
                .anyMatch(classesDir -> classesDir.toPath()
                        .resolve(runnerClassPath)
                        .toFile()
                        .isFile());
        if (!runnerExists) {
            throw new GradleException(runnerErrorMessage);
        }
    }

    public void useRunner(String runnerMainClass, String runnerClassPath, String runnerErrorMessage) {
        this.runnerMainClass = runnerMainClass;
        this.runnerClassPath = runnerClassPath;
        this.runnerErrorMessage = runnerErrorMessage;
        getManifest().getAttributes().put("Main-Class", runnerMainClass);
    }

}
