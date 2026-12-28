package dev.meak.server;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DistributedFrontletActionTest {
    private final ControllerService service = new ControllerService();
    private final FrontletControllerWrappers frontlets = mock();

    private void inject(String name, Object value) throws Exception {
        var field = ControllerService.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(service, value);
    }

    @Test
    void onlyDistributedActionsMayDeferAnUnresolvedFrontletUrlToTheBrowser() throws Exception {
        inject("frontletControllerWrappers", frontlets);
        inject("hostResolver", new NoOpComponentHostResolver());
        inject("distributedEndpoints", List.of());
        var result = new ControllerResult();
        result.setNextFrontletId("/quote");
        assertThatIllegalStateException().isThrownBy(() -> service.nextControllerWrapperAfterAction(result));

        inject("distributedEndpoints", List.of(mock(DistributedHostsEndpoint.class)));
        assertThat(service.nextControllerWrapperAfterAction(result)).isNull();
        assertThat(result.getNextFrontletId()).isEqualTo("/quote");
        result.setNextFrontletId("Unknown");
        assertThatIllegalStateException().isThrownBy(() -> service.nextControllerWrapperAfterAction(result));
        var local = mock(ControllerWrapper.class);
        when(frontlets.findFrontletById("Local")).thenReturn(Optional.of(local));
        result.setNextFrontletId("Local");
        assertThat(service.nextControllerWrapperAfterAction(result)).isSameAs(local);
    }
}
