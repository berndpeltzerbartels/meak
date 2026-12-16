package dev.meak.html;


import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocsTest {

    private final HtmlParser parser = new HtmlParser();

    private final String html = """
            <!DOCTYPE html>
            <html lang="en" xmlns:m="https://meak.dev/xsd">
            <head>
                <meta charset="UTF-8"/>
                <title>Title</title>
            </head>
            <body>
            <form m:binding="test-object">
                <div>
                    <input m:binding="integerFieldMandatory" id="integerFieldMandatory" m:error-class="error"/>
                    <label for="integerFieldMandatory" m:binding="integerFieldMandatory"
                           m:error-class="error">Integer-Field</label>
                    <div m:message-for="integerFieldMandatory"></div>
                </div>
                <div>
                    <input m:binding="integerField" id="integerField" m:error-class="error"/>
                    <label for="integerField" m:binding="integerField" m:error-class="error">Integer-Field</label>
                    <div m:message-for="integerField"></div>
                </div>
                <div>
                    <button id="save" m:action="save">Speichern</button>
                </div>
            </form>
            </body>
            </html>
            """;

    @Test
    void parseMethodAnnotations() throws Exception {
        var document = parser.parse(html);
        assertThat(document.getDocumentElement()).isNotNull();
        System.out.println("✓ MethodAnnotations.html parsed successfully");
    }


}
