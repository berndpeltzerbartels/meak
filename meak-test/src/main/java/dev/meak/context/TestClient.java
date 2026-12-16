package dev.meak.context;

import lombok.Getter;
import dev.meak.test.dom.Document;
import dev.meak.test.dom.Window;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;

@Getter
public class TestClient {
    private final AppContext appContext;
    private final IntegrationTestEnvironment testEnvironment;

    TestClient(AppContext appContext, IntegrationTestEnvironment testEnvironment) {
        this.appContext = appContext;
        this.testEnvironment = testEnvironment;
    }

    public Document getDocument() {
        return testEnvironment.getHtmlObjects().getDocument();
    }

    public LocalStorage getLocalStorage() {
        return testEnvironment.getHtmlObjects().getLocalStorage();
    }

    public SessionStorage getSessionStorage() {
        return testEnvironment.getHtmlObjects().getSessionStorage();
    }

    public Window getWindow() {
        return testEnvironment.getHtmlObjects().getWindow();
    }

    public void openPage(String uri) {
        testEnvironment.openPage(uri);
    }
}
