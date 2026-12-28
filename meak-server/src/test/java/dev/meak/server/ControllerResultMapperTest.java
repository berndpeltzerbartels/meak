package dev.meak.server;

import dev.meak.gson.GsonFactory;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ControllerResultMapperTest {

    private final ControllerResultMapper mapper = new ControllerResultMapper(new GsonFactory()::gson);

    @Test
    void navigationPreservesTypedDateParameters() {
        var result = new ControllerResult();
        var request = new ClientRequest();
        result.getFrontletParameters().put("arrival", LocalDate.of(2027, 1, 4));
        mapper.mapControllerResultToNextRequest(result, request);
        assertThat(request.getFrontletParameters()).containsEntry("arrival", "\"2027-01-04\"");
    }

    @Test
    void sharedValuesStayRequestInternal() {
        var methodResult = new ControllerMethodResult();

        var controllerResult = new ControllerResult();
        controllerResult.getSharedValues().put("game", new Object());
        mapper.mapMethodResultToControllerResult(methodResult, controllerResult);

        assertThat(controllerResult.getSharedValues()).containsKey("game");
    }
}
