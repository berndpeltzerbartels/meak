package dev.meak.server;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ControllerResultMapperTest {

    @Test
    void renderingBeforeAndAfterRefreshKeepsSubmittedInputsSeparate() {
        var action = new ControllerMethodResult();
        action.getActionParameterDefaults().put("enabled", true);
        action.getActionParameterDefaults().put("filter", "open");
        var result = new ControllerResult();
        var mapper = new ControllerResultMapper();
        mapper.mapMethodResultToControllerResult(action, result);

        assertThat(result.modelForRendering()).containsEntry("enabled", true);
        assertThat(result.getModelData()).isEmpty();

        var refresh = new ControllerMethodResult();
        refresh.getModelData().put("enabled", false);
        mapper.mapMethodResultToControllerResult(refresh, result);

        assertThat(result.modelForRendering()).containsEntry("enabled", false).containsEntry("filter", "open");
        assertThat(result.getModelData()).doesNotContainKey("filter");
        assertThat(result.getActionParameterDefaults()).containsEntry("enabled", true);
    }

    @Test
    void sharedValuesStayRequestInternal() {
        var methodResult = new ControllerMethodResult();

        var controllerResult = new ControllerResult();
        controllerResult.getSharedValues().put("game", new Object());
        new ControllerResultMapper().mapMethodResultToControllerResult(methodResult, controllerResult);

        assertThat(controllerResult.getSharedValues()).containsKey("game");
    }
}
