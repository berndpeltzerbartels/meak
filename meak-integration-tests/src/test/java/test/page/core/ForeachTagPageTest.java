package test.page.core;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ForeachTagPageTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(ForeachTagPage.class)
                .build();
    }

    @Test
    @DisplayName("foreach-tag with simple data")
    void test() {
        var client = testContext.openPage("/foreachTag.html");
        
        // Debug: print document to see what's happening
        System.out.println("=== DOCUMENT HTML ===");
        System.out.println(client.getDocument().asString());
        System.out.println("=== END DOCUMENT ===");
        
        var items = client.getDocument().getElementsByClass("item")
                .stream().map(Element::getInnerText).toList();

        assertThat(items).containsExactly("Item1", "Item2", "Item3");
    }
}
