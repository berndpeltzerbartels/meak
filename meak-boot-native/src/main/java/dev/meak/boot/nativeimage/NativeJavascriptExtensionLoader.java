package dev.meak.boot.nativeimage;

import dev.meak.context.Component;
import dev.meak.js.JavascriptExtensionLoader;
import dev.meak.resource.Resources;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class NativeJavascriptExtensionLoader extends JavascriptExtensionLoader {

    private static final String EXTENSION_INDEX = "META-INF/meak/js/extensions";

    private final Resources resources;

    public NativeJavascriptExtensionLoader(Resources resources) {
        this.resources = resources;
    }

    @Override
    public Map<String, String> loadExtensions() {
        var extensions = new LinkedHashMap<String, String>();
        if (!resources.exists(EXTENSION_INDEX)) {
            return extensions;
        }
        Arrays.stream(resources.getByPath(EXTENSION_INDEX).getContent().split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .forEach(path -> extensions.put(path, resources.getByPath(path).getContent()));
        return extensions;
    }
}
