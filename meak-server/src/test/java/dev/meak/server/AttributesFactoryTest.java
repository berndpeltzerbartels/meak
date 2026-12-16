package dev.meak.server;

import dev.meak.ClientState;
import dev.meak.LocalStorage;
import dev.meak.SessionStorage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AttributesFactoryTest {

    private final AttributesFactory attributesFactory = new AttributesFactory();

    @Test
    void methodStorageAnnotationsContributeRequestedStoreKeys() throws Exception {
        var attributes = new ComponentAttributes();

        attributesFactory.addParameterAttributes(Controller.class.getDeclaredMethod("storeValues"), attributes);

        assertThat(attributes.getLocalStorageKeys()).containsExactly("local");
        assertThat(attributes.getSessionStorageKeys()).containsExactly("session");
        assertThat(attributes.getClientStateKeys()).containsExactly("client");
    }

    static class Controller {
        @LocalStorage("local")
        @SessionStorage("session")
        @ClientState("client")
        String storeValues() {
            return "";
        }
    }
}
