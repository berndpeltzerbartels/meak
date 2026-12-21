package dev.meak.resource;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import dev.meak.utils.io.IOUtils;

/**
 * For Resource inside a jar. Will not be reloaded.
 */
@Slf4j
@Getter
class StaticResource implements Resource {

    private final String resource;
    private final String content;
    private final long lastModified;

    StaticResource(String resourcePath) {
        log.info("loading {}", resourcePath);
        this.resource = resourcePath;
        var stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) throw new NoSuchResourceException(resourcePath);
        content = IOUtils.getContent(stream, "UTF-8");
        lastModified = System.currentTimeMillis();
    }

    @Override
    public String getResourcePath() {
        return resource;
    }

    @Override
    public boolean isObsolete() {
        return false;
    }


    @Override
    public int getLength() {
        return content.length();
    }


}
