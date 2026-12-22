package dev.meak.server;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ClientState;
import dev.meak.FormData;
import dev.meak.NullAllowed;
import dev.meak.OwnedBy;
import dev.meak.SharedValue;
import dev.meak.ToastLevel;
import dev.meak.ToastMessages;
import dev.meak.UploadConfiguration;
import dev.meak.UserContext;
import dev.meak.UserContextImpl;
import dev.meak.auth.AuthenticationException;
import dev.meak.auth.AuthorizationException;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.deserialize.AccessDeniedError;
import dev.meak.deserialize.DeserializationContext;
import dev.meak.deserialize.MainDeserializer;
import dev.meak.deserialize.PostProcessingResults;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ControllerMethodParameterTest {

    @Test
    void unnamedActionParameterUsesImplicitExpressionIndex() throws Exception {
        var method = TestActions.class.getDeclaredMethod("move", Object.class, String.class, String.class);
        var deserializer = mockDeserializer();
        var request = new ClientRequest();
        request.setActionArguments(List.of("\"a2\"", "\"a4\""));
        var controllerMethod = new ControllerMethod(method, deserializer, mock(ControllerMethodResultMapper.class), mock(UploadConfiguration.class));
        var controller = new TestActions();
        var controllerResult = new ControllerResult();
        controllerResult.getSharedValues().put("game", new Object());
        setAuthenticatedContext();

        controllerMethod.invoke(request, controller, controllerResult);

        assertThat(controller.from).isEqualTo("a2");
        assertThat(controller.to).isEqualTo("a4");
    }

    @Test
    void explicitParameterIndexIsOneBased() throws Exception {
        var method = TestActions.class.getDeclaredMethod("moveWithExplicitIndexes", String.class, String.class);
        var deserializer = mockDeserializer();
        var request = new ClientRequest();
        request.setActionArguments(List.of("\"a2\"", "\"a4\""));

        var toParameter = new ControllerMethodParameter(method, method.getParameters()[0], deserializer, 0, -1, mock(UploadConfiguration.class));
        var fromParameter = new ControllerMethodParameter(method, method.getParameters()[1], deserializer, 1, -1, mock(UploadConfiguration.class));

        assertThat(toParameter.prepareParameter(request, new PostProcessingResults(), new ControllerResult())).isEqualTo("a4");
        assertThat(fromParameter.prepareParameter(request, new PostProcessingResults(), new ControllerResult())).isEqualTo("a2");
    }

    @Test
    void actionParameterIndexZeroFailsBecauseIndexesAreOneBased() throws Exception {
        var method = TestActions.class.getDeclaredMethod("invalidZeroIndex", String.class);
        var deserializer = mockDeserializer();
        var request = new ClientRequest();
        request.setActionArguments(List.of("\"a2\""));
        var parameter = new ControllerMethodParameter(method, method.getParameters()[0], deserializer, 0, -1, mock(UploadConfiguration.class));

        assertThatThrownBy(() -> parameter.prepareParameter(request, new PostProcessingResults(), new ControllerResult()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("index is 1-based");
    }

    @Test
    void userContextDoesNotCountAsPositionalActionArgument() throws Exception {
        var method = TestActions.class.getDeclaredMethod("moveWithUserContext", UserContext.class, String.class, String.class);
        var controllerMethod = new ControllerMethod(method, mockDeserializer(), mock(ControllerMethodResultMapper.class), mock(UploadConfiguration.class));
        var request = new ClientRequest();
        request.setActionArguments(List.of("\"a2\"", "\"a4\""));
        var controller = new TestActions();
        var securityAttributes = mock(SecurityAttributes.class);
        when(securityAttributes.getRoles()).thenReturn(Set.of());
        UserContextImpl.getInstance().setSecurityAttributes(securityAttributes);

        controllerMethod.invoke(request, controller, new ControllerResult());

        assertThat(controller.userContext).isSameAs(UserContext.getInstance());
        assertThat(controller.from).isEqualTo("a2");
        assertThat(controller.to).isEqualTo("a4");
    }

    @Test
    void toastMessagesParameterAddsToastMessagesToResult() throws Exception {
        var method = TestActions.class.getDeclaredMethod("toastMessages", ToastMessages.class);
        var parameter = new ControllerMethodParameter(method, method.getParameters()[0], mockDeserializer(), 0, -1, mock(UploadConfiguration.class));
        var toastMessages = (ToastMessages) parameter.prepareParameter(new ClientRequest(), new PostProcessingResults(), new ControllerResult());
        toastMessages.show("Saved", ToastLevel.SUCCESS);
        var result = new ControllerMethodResult();

        parameter.addParameterValueToResult(result, toastMessages, new ClientRequest());

        assertThat(result.getModelData()).isEmpty();
        assertThat(result.getFormData()).isEmpty();
        assertThat(result.getReturnedFormDataKeys()).isEmpty();
        assertThat(result.getToastMessages()).extracting("message").containsExactly("Saved");
        assertThat(result.getToastMessages()).extracting("level").containsExactly(ToastLevel.SUCCESS);
    }

    @Test
    void nullStorageParameterValueIsWrittenBackAsRemovalSignal() throws Exception {
        var method = TestActions.class.getDeclaredMethod("clearClientState", String.class);
        var parameter = new ControllerMethodParameter(method, method.getParameters()[0], mockDeserializer(), 0, -1, mock(UploadConfiguration.class));
        var request = new ClientRequest();
        request.getClientStateData().put("selected", null);
        var result = new ControllerMethodResult();

        var value = parameter.prepareParameter(request, new PostProcessingResults(), new ControllerResult());
        parameter.addParameterValueToResult(result, value, request);

        assertThat(value).isNull();
        assertThat(result.getClientState()).containsEntry("selected", null);
    }

    @Test
    void accessDeniedPostProcessingResultStopsInvocationWithAuthorizationException() throws Exception {
        var method = TestActions.class.getDeclaredMethod("secured");
        var controller = new TestActions();
        var controllerMethod = accessDeniedControllerMethod(method, false);
        setAuthenticatedContext();

        assertThatThrownBy(() -> controllerMethod.invoke(new ClientRequest(), controller, new ControllerResult()))
                .isInstanceOf(AuthorizationException.class)
                .hasMessageContaining("not owned");
        assertThat(controller.invoked).isFalse();
    }

    @Test
    void authenticationRequiredPostProcessingResultStopsInvocationWithAuthenticationException() throws Exception {
        var method = TestActions.class.getDeclaredMethod("secured");
        var controller = new TestActions();
        var controllerMethod = accessDeniedControllerMethod(method, true);
        setAuthenticatedContext();

        assertThatThrownBy(() -> controllerMethod.invoke(new ClientRequest(), controller, new ControllerResult()))
                .isInstanceOf(AuthenticationException.class)
                .isNotInstanceOf(AuthorizationException.class)
                .hasMessageContaining("not authenticated");
        assertThat(controller.invoked).isFalse();
    }

    private ControllerMethod accessDeniedControllerMethod(java.lang.reflect.Method method, boolean authenticationRequired) {
        return new ControllerMethod(method, mockDeserializer(), mock(ControllerMethodResultMapper.class), mock(UploadConfiguration.class)) {
            @Override
            protected Object[] prepareArgs(java.lang.reflect.Method method, ClientRequest request, PostProcessingResults postProcessingResults, ControllerResult controllerResult) {
                var message = authenticationRequired ? "not authenticated" : "not owned";
                postProcessingResults.add(new AccessDeniedError(new DeserializationContext("/model", method, OwnedBy.class, UserContext.getInstance()), message, authenticationRequired));
                return new Object[0];
            }
        };
    }

    private void setAuthenticatedContext() {
        var securityAttributes = mock(SecurityAttributes.class);
        when(securityAttributes.getRoles()).thenReturn(Set.of());
        UserContextImpl.getInstance().setSecurityAttributes(securityAttributes);
    }

    private MainDeserializer mockDeserializer() {
        var deserializer = mock(MainDeserializer.class);
        when(deserializer.deserialize(eq("\"a2\""), any(), any(), any())).thenReturn("a2");
        when(deserializer.deserialize(eq("\"a4\""), any(), any(), any())).thenReturn("a4");
        return deserializer;
    }

    @Test
    void missingRequiredFormNamesTheBindingAndAction() throws Exception {
        var method = TestActions.class.getDeclaredMethod("reject", Object.class);
        var parameter = new ControllerMethodParameter(method, method.getParameters()[0], mockDeserializer(), 0, -1, mock(UploadConfiguration.class));
        assertThatThrownBy(() -> parameter.prepareParameter(new ClientRequest(), new PostProcessingResults(), new ControllerResult()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No form data found for key decision")
                .hasMessageContaining("reject")
                .hasMessageContaining("<m:form binding=\"decision\">");
    }

    @Test
    void missingOptionalFormRemainsNull() throws Exception {
        var method = TestActions.class.getDeclaredMethod("optionalForm", Object.class);
        var parameter = new ControllerMethodParameter(method, method.getParameters()[0], mockDeserializer(), 0, -1, mock(UploadConfiguration.class));
        assertThat(parameter.prepareParameter(new ClientRequest(), new PostProcessingResults(), new ControllerResult())).isNull();
    }

    static class TestActions {

        @Action
        void reject(@FormData("decision") Object form) {}

        @Action
        void optionalForm(@NullAllowed @FormData("decision") Object form) {}


        UserContext userContext;
        String from;
        String to;
        boolean invoked;

        @Action
        void move(@SharedValue("game") Object game, @ActionParameter String from, @ActionParameter String to) {
            this.from = from;
            this.to = to;
        }

        @Action
        void moveWithUserContext(UserContext userContext, @ActionParameter(index = 1) String from, @ActionParameter(index = 2) String to) {
            this.userContext = userContext;
            this.from = from;
            this.to = to;
        }

        @Action
        void moveWithExplicitIndexes(@ActionParameter(index = 2) String to, @ActionParameter(index = 1) String from) {
        }

        @Action
        void invalidZeroIndex(@ActionParameter(index = 0) String ignored) {
        }

        @Action
        void secured() {
            invoked = true;
        }

        @Action
        void toastMessages(ToastMessages toastMessages) {
        }

        @Action
        void clearClientState(@NullAllowed @ClientState("selected") String selected) {
        }
    }
}
