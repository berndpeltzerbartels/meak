package dev.meak.plugin;

import dev.meak.tooling.DomainGenerator;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;
import org.gradle.api.tasks.*;
import org.gradle.api.tasks.options.Option;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;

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
        DomainGenerator.generate(root, getDomainName().get(), getModules().get(), getModelClasspath().getFiles(),
                getPreview().get(), getCode().get(), getLogger()::lifecycle);
    }
}
