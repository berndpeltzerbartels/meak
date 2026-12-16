package dev.meak.server;

import dev.meak.html.HtmlParser;
import dev.meak.html.document.HtmlDocument;
import dev.meak.resource.Resource;

import java.util.Collection;
import java.util.List;

class HtmlDocumentResource implements Resource {
    private final Resource source;
    private final HtmlParser htmlParser;
    private final Class<?> controllerClass;
    private final String type;
    private final String resourcePath;
    private final Collection<HtmlDocumentTransformer> transformers;
    private volatile HtmlDocument document;
    private volatile long lastModified;

    HtmlDocumentResource(Resource source, HtmlParser htmlParser, Class<?> controllerClass, String type,
                         Collection<HtmlDocumentTransformer> transformers) {
        this.source = source;
        this.htmlParser = htmlParser;
        this.controllerClass = controllerClass;
        this.type = type;
        this.resourcePath = source.getResourcePath();
        this.transformers = transformers;
        reload();
    }

    HtmlDocumentResource(HtmlDocument document, String resourcePath) {
        this.source = null;
        this.htmlParser = null;
        this.controllerClass = null;
        this.type = null;
        this.resourcePath = resourcePath;
        this.transformers = List.of();
        this.document = document;
    }

    HtmlDocument getObjectContent() {
        if (source != null && source.isObsolete()) {
            reload();
        }
        return document;
    }

    @Override
    public int getLength() {
        return getContent().length();
    }

    @Override
    public String getContent() {
        return getObjectContent().toHtml();
    }

    @Override
    public long getLastModified() {
        getObjectContent();
        return lastModified;
    }

    @Override
    public String getResourcePath() {
        return resourcePath;
    }

    @Override
    public boolean isObsolete() {
        return source != null && source.isObsolete();
    }

    private synchronized void reload() {
        if (source == null) {
            return;
        }
        if (document != null && !source.isObsolete()) {
            return;
        }
        try {
            document = transform(htmlParser.parse(source.getContent()));
            lastModified = source.getLastModified();
        } catch (Exception e) {
            throw new IllegalStateException(
                    String.format("%s template parsing failed: %s (%s)\n  Controller: %s\n  Path: %s",
                            type,
                            e.getMessage(),
                            e.getClass().getSimpleName(),
                            controllerClass.getName(),
                            source.getResourcePath()),
                    e
            );
        }
    }

    private HtmlDocument transform(HtmlDocument parsedDocument) {
        var transformedDocument = parsedDocument;
        for (var transformer : transformers) {
            transformedDocument = transformer.transform(transformedDocument);
        }
        return transformedDocument;
    }
}
