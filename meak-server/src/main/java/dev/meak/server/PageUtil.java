package dev.meak.server;

import lombok.NonNull;
import dev.meak.Page;
import dev.meak.context.AppContext;

import java.util.Collection;
import java.util.stream.Collectors;

public class PageUtil {

    public static String getUrl(@NonNull Object controller) {
        return getUrl(controller.getClass());
    }

    public static String getUrl(@NonNull Class<?> controllerClass) {
        var url = controllerClass.getAnnotation(Page.class).value();
        if (url.startsWith("/meak/")) {
            throw new IllegalStateException("Page url must not start with /meak/: " + url);
        }
        return url.endsWith(".html") ? url : url + ".html";
    }

    public static Collection<Object> getAllPageControllers() {
        return AppContext.getInstance("dev.meak").getSingletons().stream()
                .filter(o -> o.getClass().isAnnotationPresent(Page.class))
                .collect(Collectors.toSet());
    }
}
