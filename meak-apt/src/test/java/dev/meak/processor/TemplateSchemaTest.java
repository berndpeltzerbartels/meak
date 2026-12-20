package dev.meak.processor;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateSchemaTest {
    @Test
    void validationMatchesGlobalNamesInTheEditorSchema() throws Exception {
        var elements = new HashSet<String>();
        var attributes = new HashSet<String>();
        try (var schema = getClass().getResourceAsStream("/meak.xsd")) {
            assertThat(schema).isNotNull();
            var factory = DocumentBuilderFactory.newNSInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var root = factory.newDocumentBuilder().parse(schema).getDocumentElement();
            for (var node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node instanceof Element declaration) {
                    var name = "m:" + declaration.getAttribute("name");
                    switch (declaration.getLocalName()) {
                        case "element" -> elements.add(name);
                        case "attribute" -> attributes.add(name);
                    }
                }
            }
        }
        assertThat(TemplateValidationRules.FRAMEWORK_ELEMENTS).isEqualTo(elements);
        assertThat(TemplateValidationRules.FRAMEWORK_ATTRIBUTES).isEqualTo(attributes);
    }
}
