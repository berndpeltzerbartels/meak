package test.frontlet;


import dev.meak.Action;
import dev.meak.Frontlet;
import test.page.core.IndexPage;

@Frontlet
class ActionRedirectsToNewPage {

    @Action("test-action")
    Class<?> action() {
        return IndexPage.class;
    }
}
