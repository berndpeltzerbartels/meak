package dev.meak.plugin;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;
import org.gradle.api.tasks.*;
import org.gradle.api.tasks.options.Option;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Map;

@DisableCachingByDefault(because = "Creates application sources owned by the developer")
public abstract class MeakDomainTask extends DefaultTask {
    @Input @Option(option = "name", description = "Singular domain type, for example Customer")
    public abstract Property<String> getDomainName();

    @Input @Option(option = "preview", description = "List proposed files without writing sources")
    public abstract Property<Boolean> getPreview();

    @Input @Option(option = "code", description = "Preview full generated sources without writing files")
    public abstract Property<Boolean> getCode();

    @Internal public abstract DirectoryProperty getSourceRoot();
    @Input public abstract SetProperty<String> getModules();
    @Classpath public abstract ConfigurableFileCollection getModelClasspath();

    public MeakDomainTask() {
        setGroup("meak");
        setDescription("Create a CRUD page, frontlets, persistence, service and test for one domain.");
        getDomainName().convention("");
        getPreview().convention(false);
        getCode().convention(false);
    }

    @TaskAction
    public void generate() throws IOException {
        var root = getSourceRoot().get().getAsFile().toPath();
        var domain = DomainModel.detect(root, getDomainName().get(), getModules().get(), getModelClasspath().getFiles());
        var files = new DomainRenderer(domain).render();
        getLogger().lifecycle("{} | {} | {} | {} | {}", domain.pkg(), domain.language(),
                domain.spring() ? "Spring Boot" : "MEAK Boot", domain.mongo() ? "MongoDB" : "SQL", domain.fields());
        getLogger().lifecycle("Generated CRUD actions are public. Review permissions before deployment.");
        if (!domain.mongo()) getLogger().lifecycle("The generated change set creates {} on application startup. Review it before running.", domain.table());
        for (var file : files.keySet()) getLogger().lifecycle("  {}", file);
        if (getCode().get()) {
            files.forEach((path, source) -> getLogger().lifecycle("\n--- {} ---\n{}", path, source));
        }
        boolean preview = getPreview().get() || getCode().get();
        write(root, files, preview);
        if (!preview) getLogger().lifecycle("Created {} files. Review them, then run meakValidate test.", files.size());
        getLogger().lifecycle("After starting the application with {} (default port): http://localhost:8080/{}.html",
                domain.spring() ? "bootRun" : getModules().get().contains("meak-boot-native") ? "meakNativeRun" : "meakRun",
                domain.table());
    }

    static void write(Path root, Map<String, String> files, boolean preview) throws IOException {
        if (preview) return;
        for (var relative : files.keySet()) {
            var target = root.resolve(relative).normalize();
            if (!target.startsWith(root) || Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new GradleException("Cannot create " + relative + ". Choose another domain name or move the existing file.");
            }
            for (var dir = target.getParent(); !dir.equals(root); dir = dir.getParent()) {
                if (Files.exists(dir, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS))
                    throw new GradleException("Expected a source directory at " + dir + ". Check the source layout.");
            }
        }
        var created = new ArrayList<Path>();
        try {
            for (var file : files.entrySet()) {
                var path = root.resolve(file.getKey());
                Files.createDirectories(path.getParent());
                Files.createFile(path);
                created.add(path);
                Files.writeString(path, file.getValue());
            }
        } catch (IOException failure) {
            for (var path : created) {
                try { Files.deleteIfExists(path); } catch (IOException e) { failure.addSuppressed(e); }
            }
            throw failure;
        }
    }
}
