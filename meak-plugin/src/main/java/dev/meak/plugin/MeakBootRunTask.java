package dev.meak.plugin;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.options.Option;

import java.util.ArrayList;
import java.util.List;

public abstract class MeakBootRunTask extends JavaExec {

    private final List<String> applicationArgs = new ArrayList<>();
    private String port;

    public MeakBootRunTask() {
        setGroup("meak");
        setDescription("Builds and starts the MEAK jar.");
        getMainClass().set("dev.meak.boot.Runner");
    }

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getJarFile();

    public void useMainClass(String mainClass) {
        getMainClass().set(mainClass);
    }

    @Option(option = "port", description = "Server port passed as first argument to MEAK Boot.")
    public void setPort(String port) {
        this.port = port;
    }

    @Option(option = "application-args", description = "Additional arguments passed to the MEAK Boot application.")
    public void setApplicationArgs(String args) {
        applicationArgs.clear();
        if (args != null && !args.isBlank()) {
            applicationArgs.addAll(List.of(args.split("\\s+")));
        }
    }

    @Override
    public void exec() {
        classpath(getJarFile());
        setArgs(applicationArguments());
        super.exec();
    }

    private List<String> applicationArguments() {
        var result = new ArrayList<String>();
        if (port != null && !port.isBlank()) {
            result.add(port);
        }
        result.addAll(applicationArgs);
        return result;
    }
}
