package dev.meak.plugin;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.artifacts.ProjectDependency;
import org.gradle.api.file.RegularFile;
import org.gradle.api.file.SourceDirectorySet;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.compile.GroovyCompile;
import org.gradle.api.tasks.testing.Test;
import org.gradle.language.jvm.tasks.ProcessResources;
import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public class MeakPlugin implements Plugin<Project> {

    private Set<String> meakModuleNames;

    @Override
    public void apply(@NotNull Project project) {
        project.getPlugins().apply(JavaPlugin.class);

        configureDependencyManagement(project);
        configureResources(project);
        configureFrameworkComponentGeneration(project);
        project.getTasks().register("meakDomain", MeakDomainTask.class, task -> {
            var main = mainSourceSet(project);
            task.dependsOn(main.getClassesTaskName());
            task.getSourceRoot().set(project.getLayout().getProjectDirectory());
            task.getModelClasspath().from(main.getOutput().getClassesDirs(), main.getCompileClasspath());
            task.getModules().set(project.provider(() -> project.getConfigurations().getByName("compileClasspath")
                    .getAllDependencies().stream().filter(dep -> "dev.meak".equals(dep.getGroup()))
                    .map(Dependency::getName).collect(Collectors.toSet())));
        });
        configureTemplatesTask(project);
        configureTestsTask(project);
        configureValidateTask(project);
        configureFatJarCreation(project);
        configureNativeSupport(project);
        configureGroovySupport(project);
    }

    /* ----------------------------- deps & resources ----------------------------- */

    private void configureDependencyManagement(Project project) {
        var version = pluginVersion();
        var constraints = project.getDependencies().getConstraints();
        for (String module : meakModules()) {
            constraints.add("implementation", "dev.meak:" + module + ":" + version);
            constraints.add("testImplementation", "dev.meak:" + module + ":" + version);
            if (project.getConfigurations().findByName("api") != null) {
                constraints.add("api", "dev.meak:" + module + ":" + version);
            }
        }
        project.getDependencies().add("testImplementation", "dev.meak:meak-boot-starter-test:" + version);
        project.getDependencies().add("annotationProcessor", "dev.meak:meak-apt:" + version);
        project.getConfigurations().configureEach(configuration ->
                configuration.getResolutionStrategy().eachDependency(details -> {
                    var requested = details.getRequested();
                    if ("dev.meak".equals(requested.getGroup())
                            && containsMeakModule(requested.getName())
                            && (requested.getVersion() == null || requested.getVersion().isBlank())) {
                        details.useVersion(version);
                    }
                }));
        project.getTasks().withType(Test.class).configureEach(Test::useJUnitPlatform);
    }

    private boolean containsMeakModule(String moduleName) {
        return meakModules().contains(moduleName);
    }

    private Set<String> meakModules() {
        if (meakModuleNames == null) {
            meakModuleNames = loadMeakModules();
        }
        return meakModuleNames;
    }

    private Set<String> loadMeakModules() {
        try (InputStream input = getClass().getResourceAsStream("/meak-modules.txt")) {
            if (input == null) {
                throw new IllegalStateException("Unable to find 'meak-modules.txt' in classpath.");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                var modules = reader.lines()
                        .map(String::trim)
                        .filter(line -> !line.isEmpty())
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                if (modules.isEmpty()) {
                    throw new IllegalStateException("'meak-modules.txt' does not contain any MEAK modules.");
                }
                return modules;
            }
        } catch (IOException ex) {
            throw new RuntimeException("Error reading 'meak-modules.txt' from classpath.", ex);
        }
    }

    /**
     * Keep HTML templates next to JVM controllers while still placing them on the runtime classpath.
     */
    private void configureResources(Project project) {
        project.getTasks().withType(ProcessResources.class).configureEach(sync -> {
            sync.from(project.file("src/main/java"), copy -> copy.include("**/*.html"));
            project.getPlugins().withId("groovy", plugin ->
                    sync.from(project.file("src/main/groovy"), copy -> copy.include("**/*.html")));
            project.getPlugins().withId("org.jetbrains.kotlin.jvm", plugin ->
                    sync.from(project.file("src/main/kotlin"), copy -> copy.include("**/*.html")));
        });
    }


    private void configureFatJarCreation(Project project) {
        project.afterEvaluate(p -> {
            boolean usesMeakBoot = usesMeakImplementation(project, "meak-boot")
                    || usesMeakImplementation(project, "meak-boot-http");
            boolean usesMeakHttpController = usesMeakImplementation(project, "meak-http-controller")
                    || usesMeakImplementation(project, "meak-http-controller-native");

            if (usesMeakBoot || usesMeakHttpController) {
                String mainClass = usesMeakBoot ? "dev.meak.boot.Runner" : "dev.meak.http.Runner";
                String runnerClassPath = usesMeakBoot ? "dev/meak/boot/Runner.class" : "dev/meak/http/Runner.class";
                String errorMessage = usesMeakBoot
                        ? "meakJar requires exactly one application class annotated with @MeakBootApplication. "
                        + "The annotation processor generates dev.meak.boot.Runner from that class."
                        : "meakJar requires exactly one application class annotated with @MeakHttpApplication. "
                        + "The annotation processor generates dev.meak.http.Runner from that class.";
                var meakJar = project.getTasks().register("meakJar", MeakBootJarTask.class, jar -> {
                    jar.useRunner(mainClass, runnerClassPath, errorMessage);
                    jar.configure(project);
                    jar.dependsOn(project.getTasks().getByName("classes"));
                });
                project.getTasks().register("meakRun", MeakBootRunTask.class, run -> {
                    run.dependsOn(meakJar);
                    run.useMainClass(mainClass);
                    run.getJarFile().set(meakJar.flatMap(AbstractArchiveTask::getArchiveFile));
                });
            }
        });
    }

    private boolean usesMeakImplementation(Project project, String moduleName) {
        return project.getConfigurations()
                .getByName("implementation")
                .getAllDependencies()
                .stream()
                .anyMatch(dep -> dep.getGroup() != null && dep.getGroup().equals("dev.meak") && dep.getName().equals(moduleName));
    }

    private void configureNativeSupport(Project project) {
        project.afterEvaluate(p -> {
            if (!usesMeakModule(project, "meak-boot-native") && !usesMeakModule(project, "meak-http-controller-native")) {
                return;
            }
            configureNativeClassCatalogGeneration(project);
            configureNativeCatalogGeneration(project);
            configureNativeTasks(project);
        });
    }

    private void configureFrameworkComponentGeneration(Project project) {
        var main = mainSourceSet(project);
        var generatedFrameworkComponentsDir = project.getLayout().getBuildDirectory()
                .dir("generated/sources/meakFrameworkComponents/java/main");
        var generatedFrameworkComponentIndexDir = project.getLayout().getBuildDirectory()
                .dir("generated/resources/meakFrameworkComponents/main");
        var generateFrameworkComponents = project.getTasks().register("generateFrameworkComponents",
                MeakGenerateFrameworkComponentsTask.class, task -> {
                    task.getSourceFiles().from(project.fileTree("src/main/java", tree -> tree.include("**/*.java")));
                    task.getSourceFiles().from(project.fileTree("src/main/kotlin", tree -> tree.include("**/*.kt")));
                    task.getOutputDirectory().set(generatedFrameworkComponentsDir);
                    task.getRegistryIndexOutputDirectory().set(generatedFrameworkComponentIndexDir);
                    task.getProjectName().set(project.getName());
                });

        main.getJava().srcDir(project.files(generatedFrameworkComponentsDir).builtBy(generateFrameworkComponents));
        main.getResources().srcDir(generatedFrameworkComponentIndexDir);
        project.getTasks().named("compileJava").configure(task -> task.dependsOn(generateFrameworkComponents));
        project.getTasks().matching(task -> task.getName().equals("compileKotlin"))
                .configureEach(task -> task.dependsOn(generateFrameworkComponents));
        project.getTasks().named("processResources").configure(task -> task.dependsOn(generateFrameworkComponents));
        project.getTasks().matching(task -> task.getName().equals("sourcesJar"))
                .configureEach(task -> task.dependsOn(generateFrameworkComponents));
    }

    private void configureNativeClassCatalogGeneration(Project project) {
        var main = mainSourceSet(project);
        var generatedNativeClassCatalogDir = project.getLayout().getBuildDirectory()
                .dir("generated/resources/meakNativeClassCatalog/main");
        var generateNativeClassCatalog = project.getTasks().register("generateNativeClassCatalog",
                MeakGenerateNativeClassCatalogTask.class, task -> {
                    task.getSourceFiles().from(project.fileTree("src/main/java", tree -> tree.include("**/*.java")));
                    task.getSourceFiles().from(project.fileTree("src/main/kotlin", tree -> tree.include("**/*.kt")));
                    task.getOutputDirectory().set(generatedNativeClassCatalogDir);
                    task.getProjectName().set(project.getName());
        });
        main.getResources().srcDir(generatedNativeClassCatalogDir);
        project.getTasks().named("processResources").configure(task -> task.dependsOn(generateNativeClassCatalog));
        project.getTasks().matching(task -> task.getName().equals("sourcesJar"))
                .configureEach(task -> task.dependsOn(generateNativeClassCatalog));
    }

    private void configureNativeCatalogGeneration(Project project) {
        var main = mainSourceSet(project);
        var generateFrameworkComponents = project.getTasks().named("generateFrameworkComponents",
                MeakGenerateFrameworkComponentsTask.class);

        var generatedApplicationComponentsDir = project.getLayout().getBuildDirectory()
                .dir("generated/sources/meakApplicationComponents/java/main");
        var applicationComponentGeneratorTasks = project.getConfigurations()
                .getByName("compileClasspath")
                .getAllDependencies()
                .stream()
                .filter(ProjectDependency.class::isInstance)
                .map(ProjectDependency.class::cast)
                .map(dependency -> project.project(dependency.getPath()))
                .filter(dependencyProject -> dependencyProject.getTasks().findByName("generateFrameworkComponents") != null)
                .map(dependencyProject -> dependencyProject.getTasks().named("generateFrameworkComponents"))
                .toList();
        var generateApplicationComponents = project.getTasks().register("generateApplicationComponents",
                MeakGenerateApplicationComponentCatalogTask.class, task -> {
                    task.getNativeRuntimePackage().set(nativeRuntimePackageFor(project));
                    task.getRegistryIndexFiles().from(generateFrameworkComponents.flatMap(MeakGenerateFrameworkComponentsTask::getRegistryIndexOutputDirectory));
                    task.dependsOn(applicationComponentGeneratorTasks);
                    task.getRegistryIndexFiles().from(project.getConfigurations()
                            .getByName("compileClasspath")
                            .getAllDependencies()
                            .stream()
                            .filter(ProjectDependency.class::isInstance)
                            .map(ProjectDependency.class::cast)
                            .map(dependency -> project.project(dependency.getPath()))
                            .map(dependencyProject -> dependencyProject.getLayout().getBuildDirectory()
                                    .dir("generated/resources/meakFrameworkComponents/main"))
                            .toList());
                    task.getRegistryIndexFiles().from(project.getConfigurations().getByName("compileClasspath"));
                    task.getOutputDirectory().set(generatedApplicationComponentsDir);
                });

        var generatedNativeRunnerDir = project.getLayout().getBuildDirectory()
                .dir("generated/sources/meakNativeRunner/java/main");
        String nativeRuntimePackage = usesMeakModule(project, "meak-http-controller-native")
                ? "dev.meak.http.nativeimage"
                : "dev.meak.boot.nativeimage";
        String applicationAnnotation = usesMeakModule(project, "meak-http-controller-native")
                ? "MeakHttpApplication"
                : "MeakBootApplication";
        String fullyQualifiedApplicationAnnotation = usesMeakModule(project, "meak-http-controller-native")
                ? "dev.meak.http.MeakHttpApplication"
                : "dev.meak.boot.MeakBootApplication";

        var generateNativeRunner = project.getTasks().register("generateNativeRunner",
                MeakGenerateNativeRunnerTask.class, task -> {
                    task.getSourceFiles().from(project.fileTree("src/main/java", tree -> tree.include("**/*.java")));
                    task.getSourceFiles().from(project.fileTree("src/main/kotlin", tree -> tree.include("**/*.kt")));
                    task.getOutputDirectory().set(generatedNativeRunnerDir);
                    task.getNativeRuntimePackage().set(nativeRuntimePackage);
                    task.getApplicationAnnotationName().set(applicationAnnotation);
                    task.getFullyQualifiedApplicationAnnotationName().set(fullyQualifiedApplicationAnnotation);
                });

        main.getJava().srcDir(project.files(generatedApplicationComponentsDir).builtBy(generateApplicationComponents));
        main.getJava().srcDir(project.files(generatedNativeRunnerDir).builtBy(generateNativeRunner));
        project.getTasks().named("compileJava").configure(task -> {
            task.dependsOn(generateApplicationComponents);
            task.dependsOn(generateNativeRunner);
        });
        project.getTasks().matching(task -> task.getName().equals("compileKotlin"))
                .configureEach(task -> {
                    task.dependsOn(generateApplicationComponents);
                    task.dependsOn(generateNativeRunner);
                });

        var generateNativeClassCatalog = project.getTasks().named("generateNativeClassCatalog",
                MeakGenerateNativeClassCatalogTask.class);

        var generatedNativeReflectionConfigDir = project.getLayout().getBuildDirectory()
                .dir("generated/resources/meakNativeReflectionConfig/main");
        var nativeClassCatalogGeneratorTasks = project.getConfigurations()
                .getByName("compileClasspath")
                .getAllDependencies()
                .stream()
                .filter(ProjectDependency.class::isInstance)
                .map(ProjectDependency.class::cast)
                .map(dependency -> project.project(dependency.getPath()))
                .filter(dependencyProject -> dependencyProject.getTasks().findByName("generateNativeClassCatalog") != null)
                .map(dependencyProject -> dependencyProject.getTasks().named("generateNativeClassCatalog"))
                .toList();
        var generateNativeReflectionConfig = project.getTasks().register("generateNativeReflectionConfig",
                MeakGenerateNativeReflectionConfigTask.class, task -> {
                    task.getClassCatalogFiles().from(generateNativeClassCatalog.flatMap(MeakGenerateNativeClassCatalogTask::getOutputDirectory));
                    task.dependsOn(nativeClassCatalogGeneratorTasks);
                    task.getClassCatalogFiles().from(project.getConfigurations()
                            .getByName("compileClasspath")
                            .getAllDependencies()
                            .stream()
                            .filter(ProjectDependency.class::isInstance)
                            .map(ProjectDependency.class::cast)
                            .map(dependency -> project.project(dependency.getPath()))
                            .map(dependencyProject -> dependencyProject.getLayout().getBuildDirectory()
                                    .dir("generated/resources/meakNativeClassCatalog/main"))
                            .toList());
                    task.getClassCatalogFiles().from(project.getConfigurations().getByName("runtimeClasspath"));
                    task.getOutputDirectory().set(generatedNativeReflectionConfigDir);
                });

        var generatedNativeProxyConfigDir = project.getLayout().getBuildDirectory()
                .dir("generated/resources/meakNativeProxyConfig/main");
        var generateNativeProxyConfig = project.getTasks().register("generateNativeProxyConfig",
                MeakGenerateNativeProxyConfigTask.class, task -> {
                    task.getSourceFiles().from(project.fileTree("src/main/java", tree -> tree.include("**/*.java")));
                    task.getSourceFiles().from(project.fileTree("src/main/kotlin", tree -> tree.include("**/*.kt")));
                    task.getOutputDirectory().set(generatedNativeProxyConfigDir);
                });

        var generatedNativeResourceCatalogDir = project.getLayout().getBuildDirectory()
                .dir("generated/resources/meakNativeResourceCatalog/main");
        var generateNativeResourceCatalog = project.getTasks().register("generateNativeResourceCatalog",
                MeakGenerateNativeResourceCatalogTask.class, task -> {
                    task.getApplicationResourceRoots().from(project.getLayout().getProjectDirectory().dir("src/main/resources"));
                    task.getApplicationResourceRoots().from(project.getLayout().getProjectDirectory().dir("src/main/java"));
                    project.getPlugins().withId("groovy", plugin ->
                            task.getApplicationResourceRoots().from(project.getLayout().getProjectDirectory().dir("src/main/groovy")));
                    project.getPlugins().withId("org.jetbrains.kotlin.jvm", plugin ->
                            task.getApplicationResourceRoots().from(project.getLayout().getProjectDirectory().dir("src/main/kotlin")));
                    task.getClasspathFiles().from(project.getConfigurations().getByName("runtimeClasspath"));
                    task.getOutputDirectory().set(generatedNativeResourceCatalogDir);
                });

        // A consuming native application cannot rediscover repository interfaces from library sources.
        main.getResources().srcDir(generatedNativeProxyConfigDir);
        main.getResources().srcDir(generatedNativeReflectionConfigDir);
        main.getResources().srcDir(generatedNativeResourceCatalogDir);
        project.getTasks().named("processResources").configure(task -> {
            task.dependsOn(generateNativeProxyConfig);
            task.dependsOn(generateNativeReflectionConfig);
            task.dependsOn(generateNativeResourceCatalog);
        });
        project.getTasks().matching(task -> task.getName().equals("sourcesJar"))
                .configureEach(task -> {
                    task.dependsOn(generateApplicationComponents);
                    task.dependsOn(generateNativeRunner);
                    task.dependsOn(generateNativeProxyConfig);
                    task.dependsOn(generateNativeReflectionConfig);
                    task.dependsOn(generateNativeResourceCatalog);
                });
    }

    private void configureNativeTasks(Project project) {
        var main = mainSourceSet(project);
        var executable = project.getLayout().getBuildDirectory()
                .file("native/" + project.getName());
        var hostExecutable = project.getLayout().getBuildDirectory()
                .file("native/" + project.getName() + "-host");
        var graalVmHome = project.getProviders().gradleProperty("graalVmHome")
                .orElse(project.getProviders().environmentVariable("GRAALVM_HOME"));
        var nativeImageArgs = project.getProviders().gradleProperty("meakNativeImageArgs")
                .map(MeakNativeCompileTask::parseNativeImageArgs)
                .orElse(MeakNativeCompileTask.DEFAULT_NATIVE_IMAGE_ARGS);
        var hostNativeImageArgs = nativeImageArgs.map(MeakNativeCompileTask::forHostNativeImageArgs);

        var nativeCompile = project.getTasks().register("meakNativeCompile", MeakNativeCompileTask.class, task -> {
            configureNativeCompileTask(project, main, graalVmHome, nativeImageArgs, executable, task);
        });

        project.getTasks().register("meakNativeCompileForHost", MeakNativeCompileTask.class, task -> {
            task.setDescription("Compiles the MEAK Boot Native application for the current build host with GraalVM native-image.");
            configureNativeCompileTask(project, main, graalVmHome, hostNativeImageArgs, hostExecutable, task);
        });

        project.getTasks().register("meakNativeRun", MeakNativeRunTask.class, task -> {
            task.dependsOn(nativeCompile);
            task.getExecutableFile().set(executable);
        });

        project.getTasks().register("meakNativeSmokeTest", MeakNativeSmokeTestTask.class, task -> {
            task.dependsOn(nativeCompile);
            task.getExecutableFile().set(executable);
            task.getPort().convention(8098);
        });
    }

    private void configureNativeCompileTask(Project project,
                                           SourceSet main,
                                           Provider<String> graalVmHome,
                                           Provider<List<String>> nativeImageArgs,
                                           Provider<RegularFile> executable,
                                           MeakNativeCompileTask task) {
        task.dependsOn(project.getTasks().named("classes"));
        task.dependsOn(project.getTasks().named("generateNativeReflectionConfig"));
        task.dependsOn(project.getTasks().named("generateNativeProxyConfig"));
        task.getNativeClasspath().from(main.getOutput());
        task.getNativeClasspath().from(project.getConfigurations().getByName("runtimeClasspath"));
        task.getGraalVmHome().set(graalVmHome);
        task.getNativeImageArgs().set(nativeImageArgs);
        task.getMainClass().set(nativeMainClass(project));
        task.getExecutableFile().set(executable);
        task.getReflectionConfig().set(project.getLayout().getBuildDirectory()
                .file("generated/resources/meakNativeReflectionConfig/main/META-INF/native-image/dev.meak/"
                        + project.getName() + "/reflect-config.json"));
        task.getProxyConfig().set(project.getLayout().getBuildDirectory()
                .file("generated/resources/meakNativeProxyConfig/main/META-INF/native-image/dev.meak/"
                        + project.getName() + "/proxy-config.json"));
    }

    private String nativeMainClass(Project project) {
        return usesMeakModule(project, "meak-http-controller-native")
                ? "dev.meak.http.nativeimage.NativeApp"
                : "dev.meak.boot.nativeimage.NativeApp";
    }

    private String nativeRuntimePackageFor(Project project) {
        return usesMeakModule(project, "meak-http-controller-native")
                ? "dev.meak.http.nativeimage"
                : "dev.meak.boot.nativeimage";
    }

    private boolean usesMeakModule(Project project, String moduleName) {
        return project.getConfigurations()
                .getByName("implementation")
                .getAllDependencies()
                .stream()
                .anyMatch(dep -> dep.getGroup() != null && dep.getGroup().equals("dev.meak") && dep.getName().equals(moduleName));
    }

    private void configureGroovySupport(Project project) {
        project.getPlugins().withId("groovy", plugin -> {
            configureGroovyAnnotationProcessing(project);
            configureGroovyTemplatesTask(project);
            configureGroovyTestsTask(project);
            configureGroovyValidation(project);
        });
    }

    private void configureGroovyValidation(Project project) {
        var main = mainSourceSet(project);
        var validate = project.getTasks().named("meakValidate", MeakValidateTask.class);
        var groovy = project.getTasks().register("meakGroovyValidate", GroovyCompile.class, task -> {
            task.setSource(groovySources(main));
            task.setClasspath(main.getCompileClasspath().plus(project.files(project.getTasks().named("compileJava"))));
            task.getDestinationDirectory().set(project.getLayout().getBuildDirectory().dir("tmp/meak-groovy-validate"));
            task.getOptions().setAnnotationProcessorPath(buildApClasspath(project).plus(main.getCompileClasspath()));
            task.getOptions().getCompilerArgs().addAll(List.of("-processor", "dev.meak.processor.MeakValidateProcessor",
                    "-Ameak.projectDir=" + project.getProjectDir().getAbsolutePath()));
            task.getOptions().getCompilerArgumentProviders().add(() -> validate.get().isAllErrors()
                    ? List.of("-Ameak.allErrors=true") : List.of());
            task.getOutputs().upToDateWhen(t -> false);
        });
        validate.configure(task -> task.dependsOn(groovy));
    }

    private void configureGroovyAnnotationProcessing(Project project) {
        Configuration apClasspath = project.getConfigurations().getByName("annotationProcessor");
        project.getTasks().withType(GroovyCompile.class).configureEach(task -> {
            task.getGroovyOptions().setJavaAnnotationProcessing(true);
            task.getOptions().setAnnotationProcessorPath(apClasspath);
        });
    }



    /* ----------------------------- meakTemplates task ---------------------------- */

    private void configureTemplatesTask(Project project) {
        SourceSet main = mainSourceSet(project);

        Configuration apClasspath = buildApClasspath(project);

        // Templates should go to src/main/java, not build output
        File sourceJavaDir = javaSourceBase(main, project);

        project.getTasks().register("meakTemplates", MeakTemplateTask.class, task -> {
            task.setGroup("meak");
            task.setDescription("Scaffolds missing MEAK HTML templates for page and frontlet controllers.");
            task.dependsOn(project.getTasks().named("generateFrameworkComponents"));

            // inputs for javac/AP
            task.setSource(main.getAllJava());
            task.setClasspath(main.getCompileClasspath());

            // AP path: only the processor, pinned to plugin version
            task.getOptions().setAnnotationProcessorPath(apClasspath);

            // fixed processor FQCN & output to src/main/java
            task.getProcessorFqcn().set("dev.meak.processor.MeakTemplateProcessor");
            task.getOutputDir().set(sourceJavaDir);

            // lock to prevent user mutation
            lock(task);

            // Always run - don't cache based on inputs
            // This ensures deleted templates are regenerated
            task.getOutputs().upToDateWhen(t -> false);

            // up-to-date inputs
            task.getInputs()
                    .files(main.getAllJava().getSourceDirectories())
                    .withPropertyName("meakSources");
        });
    }

    /* ----------------------------- meakTests task -------------------------------- */

    private void configureTestsTask(Project project) {
        SourceSet main = mainSourceSet(project);
        SourceSetContainer sets = project.getExtensions().getByType(SourceSetContainer.class);
        SourceSet test = sets.getByName(SourceSet.TEST_SOURCE_SET_NAME);

        Configuration apClasspath = buildApClasspath(project);

        // Tests should go to src/test/java
        File testJavaDir = firstSourceDir(test.getJava(), new File(project.getProjectDir(), "src/test/java"));

        project.getTasks().register("meakTests", MeakTestTask.class, task -> {
            task.setGroup("meak");
            task.setDescription("Scaffolds missing MEAK integration tests for page controllers.");
            task.dependsOn(project.getTasks().named("generateFrameworkComponents"));

            // inputs for javac/AP
            task.setSource(main.getAllJava());
            task.setClasspath(main.getCompileClasspath());

            // AP path: only the processor, pinned to plugin version
            task.getOptions().setAnnotationProcessorPath(apClasspath);

            // fixed processor FQCN & output to src/test/java
            task.getProcessorFqcn().set("dev.meak.processor.MeakTestProcessor");
            task.getOutputDir().set(testJavaDir);

            // lock to prevent user mutation
            lockTestTask(task);

            // Always run - don't cache based on inputs
            // This ensures deleted tests are regenerated
            task.getOutputs().upToDateWhen(t -> false);

            // up-to-date inputs
            task.getInputs()
                    .files(main.getAllJava().getSourceDirectories())
                    .withPropertyName("meakSources");
        });
    }

    /* ----------------------------- validate task -------------------------------- */

    private void configureValidateTask(Project project) {
        SourceSet main = mainSourceSet(project);
        Configuration apClasspath = buildApClasspath(project);

        project.getTasks().register("meakValidate", MeakValidateTask.class, task -> {
            task.setGroup("meak");
            task.setDescription("Validates MEAK controllers and templates.");
            task.dependsOn(project.getTasks().named("generateFrameworkComponents"));
            task.setSource(main.getAllJava());
            task.setClasspath(main.getCompileClasspath());
            task.getOptions().setAnnotationProcessorPath(apClasspath.plus(main.getCompileClasspath()));
            task.getProcessorFqcn().set("dev.meak.processor.MeakValidateProcessor");
            project.getPlugins().withId("org.jetbrains.kotlin.jvm", plugin -> {
                var classes = project.getLayout().getBuildDirectory().dir("classes/kotlin/main");
                task.dependsOn("compileKotlin");
                task.setClasspath(main.getCompileClasspath().plus(project.files(classes)));
                task.getOptions().getCompilerArgs().add("-Ameak.kotlinClasses=" + classes.get().getAsFile());
            });
            lockValidateTask(task);
            task.getOutputs().upToDateWhen(t -> false);
            task.getInputs()
                    .files(main.getAllJava().getSourceDirectories())
                    .withPropertyName("meakSources");
        });
    }

    private void configureGroovyTemplatesTask(Project project) {
        SourceSet main = mainSourceSet(project);
        SourceDirectorySet groovySources = groovySources(main);
        File resourcesDir = firstSourceDir(main.getResources(), new File(project.getProjectDir(), "src/main/resources"));
        Configuration apClasspath = buildApClasspath(project);

        var groovyTemplates = project.getTasks().register("meakGroovyTemplates", MeakGroovyTemplateTask.class, task -> {
            task.setGroup("meak");
            task.setDescription("Scaffolds missing MEAK HTML templates for Groovy page and frontlet controllers.");
            task.setSource(groovySources);
            task.setClasspath(main.getCompileClasspath());
            task.getOptions().setAnnotationProcessorPath(apClasspath);
            task.getProcessorFqcn().set("dev.meak.processor.MeakTemplateProcessor");
            task.getOutputDir().set(resourcesDir);
            task.getTemplateSources().from(groovySources.getSourceDirectories());
            lockGroovyTemplateTask(task);
            task.getOutputs().upToDateWhen(t -> false);
            task.getInputs()
                    .files(groovySources.getSourceDirectories())
                    .withPropertyName("meakGroovySources");
        });

        project.getTasks().named("meakTemplates").configure(task -> task.dependsOn(groovyTemplates));
    }

    private void configureGroovyTestsTask(Project project) {
        SourceSet main = mainSourceSet(project);
        SourceSetContainer sets = project.getExtensions().getByType(SourceSetContainer.class);
        SourceSet test = sets.getByName(SourceSet.TEST_SOURCE_SET_NAME);
        SourceDirectorySet groovySources = groovySources(main);
        File testGroovyDir = firstSourceDir(groovySources(test), new File(project.getProjectDir(), "src/test/groovy"));
        Configuration apClasspath = buildApClasspath(project);

        var groovyTests = project.getTasks().register("meakGroovyTests", MeakGroovyTestTask.class, task -> {
            task.setGroup("meak");
            task.setDescription("Scaffolds missing MEAK integration tests for Groovy page controllers.");
            task.dependsOn(project.getTasks().named("generateFrameworkComponents"));
            task.setSource(groovySources);
            task.setClasspath(main.getCompileClasspath());
            task.getOptions().setAnnotationProcessorPath(apClasspath);
            task.getProcessorFqcn().set("dev.meak.processor.MeakTestProcessor");
            task.getOutputDir().set(testGroovyDir);
            lockGroovyTestTask(task);
            task.getOutputs().upToDateWhen(t -> false);
            task.getInputs()
                    .files(groovySources.getSourceDirectories())
                    .withPropertyName("meakGroovySources");
        });

        project.getTasks().named("meakTests").configure(task -> task.dependsOn(groovyTests));
    }

    /* ----------------------------- helpers -------------------------------------- */

    private SourceSet mainSourceSet(Project project) {
        SourceSetContainer sets = project.getExtensions().getByType(SourceSetContainer.class);
        return sets.getByName(SourceSet.MAIN_SOURCE_SET_NAME);
    }

    private SourceDirectorySet groovySources(SourceSet sourceSet) {
        return (SourceDirectorySet) sourceSet.getExtensions().getByName("groovy");
    }

    private File firstSourceDir(SourceDirectorySet sources, File fallback) {
        Set<File> srcDirs = sources.getSrcDirs();
        return srcDirs.isEmpty() ? fallback : srcDirs.iterator().next();
    }

    /**
     * Build AP classpath: only meak-apt pinned to this plugin's version (user cannot override).
     */
    private Configuration buildApClasspath(Project project) {
        String apCoord = "dev.meak:meak-apt:" + pluginVersion();
        Dependency apDep = project.getDependencies().create(apCoord);
        Configuration apConf = project.getConfigurations().detachedConfiguration(apDep);
        apConf.setCanBeConsumed(false);
        apConf.setCanBeResolved(true);
        apConf.setTransitive(true);
        return apConf;
    }

    /**
     * First Java src dir or fallback to src/main/java.
     */
    private File javaSourceBase(SourceSet main, Project project) {
        Set<File> srcDirs = main.getJava().getSrcDirs();
        return srcDirs.isEmpty()
                ? new File(project.getProjectDir(), "src/main/java")
                : srcDirs.iterator().next();
    }

    private void lock(MeakTemplateTask task) {
        task.getProcessorFqcn().finalizeValue();
        task.getProcessorFqcn().disallowChanges();
        task.getOutputDir().finalizeValue();
        task.getOutputDir().disallowChanges();
    }

    private void lockTestTask(MeakTestTask task) {
        task.getProcessorFqcn().finalizeValue();
        task.getProcessorFqcn().disallowChanges();
        task.getOutputDir().finalizeValue();
        task.getOutputDir().disallowChanges();
    }

    private void lockValidateTask(MeakValidateTask task) {
        task.getProcessorFqcn().finalizeValue();
        task.getProcessorFqcn().disallowChanges();
    }

    private void lockGroovyTemplateTask(MeakGroovyTemplateTask task) {
        task.getProcessorFqcn().finalizeValue();
        task.getProcessorFqcn().disallowChanges();
        task.getOutputDir().finalizeValue();
        task.getOutputDir().disallowChanges();
    }

    private void lockGroovyTestTask(MeakGroovyTestTask task) {
        task.getProcessorFqcn().finalizeValue();
        task.getProcessorFqcn().disallowChanges();
        task.getOutputDir().finalizeValue();
        task.getOutputDir().disallowChanges();
    }

    /* ----------------------------- version & io --------------------------------- */

    private String pluginVersion() {
        try (InputStream input = getClass().getResourceAsStream("/plugin-version.txt")) {
            if (input == null) {
                throw new IllegalStateException("Unable to find 'plugin-version.txt' in classpath.");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining(System.lineSeparator())).trim();
            }
        } catch (IOException ex) {
            throw new RuntimeException("Error reading 'plugin-version.txt' from classpath.", ex);
        }
    }

    @SuppressWarnings("unused")
    private String readContent(String resource) {
        try {
            return Files.readString(Paths.get(getClass().getResource(resource).toURI()));
        } catch (IOException | URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }
}
