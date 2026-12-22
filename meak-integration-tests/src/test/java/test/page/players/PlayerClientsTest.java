package test.page.players;

import dev.meak.RefreshEventPublisher;
import dev.meak.auth.UserAccountImpl;
import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestClient;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerClientsTest {
    @Test
    void clientsKeepTheirIdentityAndTabStateAcrossTargetedRefreshes() {
        var context = IntegrationTestContext.builder().withSingleton(PlayerPage.class).build();
        assertThat(context.getSingletons(RefreshEventPublisher.class)).hasSize(1);
        var alice = player(context, "alice");
        var second = player(context, "alice");
        var bob = player(context, "bob");
        alice.getDocument().getElementById("choose").click();
        context.getSingleton(PlayerPage.class).turn = 1;
        var events = context.getSingleton(RefreshEventPublisher.class);
        events.publishToUser("turn", "alice");
        assertThat(view(alice)).isEqualTo("alice/alice game/1");
        assertThat(view(second)).isEqualTo("alice/null/1");
        assertThat(view(bob)).isEqualTo("bob/null/0");
        assertThat(alice.getDocument().getElementsByClass("meak-toast")).hasSize(1);
        assertThat(bob.getDocument().getElementsByClass("meak-toast")).isEmpty();
        var toast = alice.getDocument().getElementsByClass("meak-toast").get(0);
        events.publishToUser("turn", "alice");
        assertThat(alice.getDocument().getElementsByClass("meak-toast")).containsExactly(toast);
        toast.remove();
        events.publishToUser("turn", "alice");
        assertThat(alice.getDocument().getElementsByClass("meak-toast")).isEmpty();
        events.publishToClient("turn", bob.getLocalStorage().getItem("meak.clientId"));
        assertThat(view(bob)).isEqualTo("bob/null/1");
    }

    private TestClient player(IntegrationTestContext context, String name) {
        var account = new UserAccountImpl();
        account.setUserId(name);
        account.setRoles(Set.of("PLAYER"));
        var client = context.createClient(account);
        client.openPage("/players.html");
        return client;
    }

    private String view(TestClient client) {
        return client.getDocument().getElementById("view").getInnerText();
    }
}
