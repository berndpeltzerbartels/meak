package dev.meak.js;

import dev.meak.resource.Resource;

public interface JavascriptProvider {
    Resource getCompressedJavascript();

    Resource getSourceMap();
}
