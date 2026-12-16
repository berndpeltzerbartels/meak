package dev.meak.test.dom;

import dev.meak.html.HtmlParser;

class DocumentBuilder {

    static Document build(String html) {
        var htmlDocument = new HtmlParser().parse(html);
        return DocumentMapper.map(htmlDocument);
    }

}
