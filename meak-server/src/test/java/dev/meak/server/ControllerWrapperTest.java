package dev.meak.server;

import dev.meak.ModelData;
import dev.meak.SharedValue;
import dev.meak.UploadConfiguration;
import dev.meak.UserContextImpl;
import dev.meak.deserialize.MainDeserializer;
import dev.meak.http.RequestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.Queue;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ControllerWrapperTest {

    private ControllerWrapper controllerWrapper;
    private ExampleController controller;

    @BeforeEach
    void setUp() {
        var deserializer = mock(MainDeserializer.class);
        var controllerResultMapper = mock(ControllerResultMapper.class);
        var wrapperFactory = new ControllerWrapperFactory(deserializer, new ControllerMethodResultMapper(mock(), new PathResolver()), controllerResultMapper, mock(UploadConfiguration.class));
        controller = new ExampleController();
        controllerWrapper = wrapperFactory.createControllerWrapper("test", controller, ControllerWrapper.class);
        RequestContext.createInstance(mock(), mock());
        UserContextImpl.getInstance().setSecurityAttributes(mock());
    }

    @AfterEach
    void clearRequest() {
        RequestContext.clear();
    }

    @Test
    void requestOwnsTheUserAndNeverCarriesItOverToItsSuccessor() {
        var user = UserContextImpl.getInstance();
        user.setClientId("client-one");
        RequestContext.createInstance(mock(), mock());
        var next = UserContextImpl.getInstance();
        assertThat(next).isNotSameAs(user);
        assertThat(next.getClientId()).isNull();
        assertThat(next.getUserId()).isNull();
        assertThat(next.getRoles()).isEmpty();
        assertThat(next.isAuthenticated()).isFalse();
        next.setClientId("client-two");
        RequestContext.removeInstance();
        assertThat(dev.meak.UserContext.getInstance().getClientId()).isNull();
    }

    @Test
    void missingActionNamesTheTargetController() {
        var request = new ClientRequest();
        request.setAction("save");
        assertThatThrownBy(() -> controllerWrapper.invokeActionMethod(request, new ControllerResult()))
                .hasMessageContaining("No action-method found for action save in controller " + ExampleController.class.getName())
                .hasMessageContaining("@Action");
    }

    @Test
    void invokeGetModelMethods() {
        controllerWrapper.invokeGetModelMethods(new ClientRequest(), new ControllerResult());

        // Verify the order of method invocations
        var invocationOrder = controller.getInvocationOrder();
        assertThat(invocationOrder).hasSize(3);
        assertThat(invocationOrder.poll()).isEqualTo("initializeQueue");
        assertThat(invocationOrder.poll()).isEqualTo("processQueue");
        assertThat(invocationOrder.poll()).isEqualTo("generateModel");
    }

    @Test
    void modelDataValueAndVarNameMustNotDiffer() {
        var deserializer = mock(MainDeserializer.class);
        var controllerResultMapper = mock(ControllerResultMapper.class);
        var wrapperFactory = new ControllerWrapperFactory(deserializer, new ControllerMethodResultMapper(mock(), new PathResolver()), controllerResultMapper, mock(UploadConfiguration.class));
        var wrapper = wrapperFactory.createControllerWrapper("test", new InvalidModelDataNameController(), ControllerWrapper.class);

        assertThatThrownBy(() -> wrapper.invokeGetModelMethods(new ClientRequest(), new ControllerResult()))
                .hasMessageContaining("@ModelData value and varName differ");
    }

    static class ExampleController {

        private final Queue<String> invocationOrder = new LinkedList<>();

        @SharedValue("queue")
        public Queue<String> initializeQueue() {
            invocationOrder.add("initializeQueue");
            return new LinkedList<>();
        }

        @SharedValue("processedQueue")
        public Queue<String> processQueue(@SharedValue("queue") Queue<String> queue) {
            invocationOrder.add("processQueue");
            queue.add("processed");
            return queue;
        }

        @ModelData("finalModel")
        public String generateModel(@SharedValue("processedQueue") Queue<String> processedQueue) {
            invocationOrder.add("generateModel");
            return "Model with data: " + processedQueue.toString();
        }

        public Queue<String> getInvocationOrder() {
            return invocationOrder;
        }
    }

    static class InvalidModelDataNameController {

        @ModelData(value = "one", varName = "two")
        public String invalid() {
            return "invalid";
        }
    }
}
