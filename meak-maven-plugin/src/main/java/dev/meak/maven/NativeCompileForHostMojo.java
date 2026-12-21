package dev.meak.maven;

import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.MojoFailureException;

import java.io.IOException;

public final class NativeCompileForHostMojo extends NativeCompileMojo {
    @Override
    void build() throws IOException, DependencyResolutionRequiredException, MojoFailureException {
        compile(true);
    }
}
