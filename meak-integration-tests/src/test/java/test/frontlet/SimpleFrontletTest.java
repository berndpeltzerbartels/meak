package test.frontlet;

import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SimpleFrontletTest {

    private IntegrationTestContext testContext;

    @BeforeEach
    void init() {
        testContext = IntegrationTestContext.builder()
                .withSingleton(SimpleFrontlet.class)
                .withSingleton(FrontletPage.class)
                .build();
    }

    @Test
    void test() {
        testContext.getSingleton(FrontletPage.class).setFrontletId("SimpleFrontlet");
        var client = testContext.openPage(FrontletPage.class);

        System.out.println(client.getDocument().asString());
        assertThat(client.getDocument().getElementById("greeting").getInnerText()).isEqualTo("Huhu !");
    }
}
