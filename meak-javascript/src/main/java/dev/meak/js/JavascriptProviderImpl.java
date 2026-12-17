package dev.meak.js;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;
import dev.meak.context.Init;
import dev.meak.resource.Resource;
import dev.meak.resource.Resources;
import dev.meak.resource.StringResource;

import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class JavascriptProviderImpl implements JavascriptProvider {

    private final JavascriptExtensionLoader extensionLoader;
    private final Resources resources;

    @Getter
    private Resource compressedJavascript;

    @Getter
    private Resource sourceMap;

    @Init
    public void init() {
        String extensions = extensionJavascript();
        this.compressedJavascript = new StringResource(extensions.isEmpty()
                ? meakMinJs()
                : "(function() {\n" + meakMinJs() + extensions + "\n})();");
        this.sourceMap = resources.getByPath("meak.min.js.map");
    }


    private String meakMinJs() {
        return resources.getByPath("meak.min.js").getContent();
    }

    private String extensionJavascript() {
        Map<String, String> extensions = extensionLoader.loadExtensions();
        if (extensions.isEmpty()) {
            return "";
        }
        return extensions.entrySet().stream()
                .map(entry -> "\n;\n/* " + entry.getKey() + " */\n" + entry.getValue())
                .collect(Collectors.joining());
    }
}
