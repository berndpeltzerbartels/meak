package test.page.security;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.ServerOnly;
import dev.meak.Upload;

@Page("/server-only.html")
class ServerOnlyPage {
    record Account(String name, @ServerOnly String passwordHash) {}
    static class Attachment {
        @ServerOnly @Upload("file") String content = "server value";
    }

    int saves;

    @Action("upload")
    void upload(@FormData("attachment") Attachment input) {
        saves++;
    }


    @ModelData("profile")
    @FormData("account")
    Account account() {
        return new Account("Ada", "private-value");
    }

    @Action("save")
    @FormData("account")
    Account save(@FormData("account") Account input) {
        saves++;
        return new Account(input.name(), "private-value");
    }
}
