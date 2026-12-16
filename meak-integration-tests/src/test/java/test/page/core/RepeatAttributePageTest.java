package test.page.core;

import dev.meak.context.IntegrationTestContext;
import dev.meak.test.dom.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RepeatAttributePageTest {
    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(RepeatAttributePage.class)
                .build();
    }

    @Test
    void test() {
        var client = testContext.openPage("/repeatAttr.html");
        var items = client.getDocument().getElementsByClass("item")
                .stream().map(Element::getInnerText).toList();

        assertThat(items).containsExactly("Item1", "Item2", "Item3");
    }
}
