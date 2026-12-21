package dev.meak.maven;

import dev.meak.tooling.DomainGenerator;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.model.Dependency;

import java.io.File;
import java.io.IOException;
import java.util.stream.Collectors;

public final class DomainMojo extends MeakMojo {
    private String domainName;
    private boolean preview;
    private boolean code;

    @Override
    void build() throws IOException, DependencyResolutionRequiredException {
        if (domainName == null || domainName.isBlank())
            throw new IllegalArgumentException("Specify a singular type with -Dname=Customer.");
        var modules = project.getDependencies().stream().filter(d -> "dev.meak".equals(d.getGroupId()))
                .filter(d -> !"test".equals(d.getScope())).map(Dependency::getArtifactId).collect(Collectors.toSet());
        var classpath = project.getCompileClasspathElements().stream().map(File::new).collect(Collectors.toSet());
        DomainGenerator.generate(project.getBasedir().toPath(), domainName, modules, classpath, preview, code, getLog()::info);
    }
}
