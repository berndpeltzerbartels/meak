package dev.meak.server;

import dev.meak.html.document.HtmlDocument;

public interface HtmlDocumentTransformer {

    HtmlDocument transform(HtmlDocument document);
}
