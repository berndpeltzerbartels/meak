package dev.meak.server;

import com.google.gson.JsonParser;
import lombok.RequiredArgsConstructor;
import dev.meak.*;
import dev.meak.PathVariable;
import dev.meak.auth.AuthenticationException;
import dev.meak.deserialize.MainDeserializer;
import dev.meak.deserialize.AccessDeniedError;
import dev.meak.deserialize.DeserializationContext;
import dev.meak.deserialize.InvalidValueError;
import dev.meak.deserialize.PostProcessingResults;
import dev.meak.http.HttpRequest;
import dev.meak.http.HttpResponse;
import dev.meak.http.RequestContext;
import dev.meak.utils.lang.ClassUtils;
import dev.meak.utils.lang.FieldUtil;
import dev.meak.validation.ValidatorMessages;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.function.Supplier;

@RequiredArgsConstructor
class ControllerMethodParameter {
    private final Method method;
    private final Parameter parameter;
    private final MainDeserializer deserializer;
    private final int parameterIndex;
    private final int positionalParameterIndex;
    private final UploadConfiguration uploadConfiguration;

    // TODO Validation: only one of these annotation in parameter
    Object prepareParameter(ClientRequest request, PostProcessingResults postProcessingResults, ControllerResult controllerResult) throws Exception {
        var userContext = UserContextImpl.getInstance();
        if (parameter.getType().equals(HttpRequest.class)) {
            return RequestContext.getInstance().getRequest();
        } else if (parameter.getType().equals(HttpResponse.class)) {
            return RequestContext.getInstance().getResponse();
        } else if (parameter.getType().equals(RequestContext.class)) {
            return RequestContext.getInstance();
        } else if (parameter.getType().equals(ToastMessages.class)) {
            return new ToastMessages();
        } else if (parameter.getType().equals(ValidatorMessages.class)
                && method.isAnnotationPresent(FormData.class) && !method.isAnnotationPresent(Action.class)) {
            return controllerResult.getValidatorMessages();
        } else if (parameter.isAnnotationPresent(FormData.class)) {
            return deserializeFormDataParameter(parameter, request, postProcessingResults);
        } else if (parameter.isAnnotationPresent(Upload.class)) {
            return uploadParameter(parameter, postProcessingResults);
        } else if (parameter.isAnnotationPresent(UserId.class)) {
            checkAuthenticated();
            return validateAndRetrieve(userContext::getUserId, "UserId expected, but it was null");
        } else if (parameter.isAnnotationPresent(ClientId.class)) {
            return validateAndRetrieve(request::getClientId, "ClientId expected, but it was null");
        } else if (parameter.isAnnotationPresent(QueryParameter.class)) {
            return deserializeUrlParameter(parameter, request, postProcessingResults);
        } else if (parameter.isAnnotationPresent(dev.meak.PathVariable.class)) {
            return deserializePathVariable(parameter, request, postProcessingResults);
        } else if (parameter.isAnnotationPresent(ActionParameter.class)) {
            return deserializeActionParameter(parameter, request, postProcessingResults);
        } else if (parameter.isAnnotationPresent(FrontletParameter.class)) {
            return deserializeComponentParameter(parameter, request, postProcessingResults, parameter.getAnnotation(FrontletParameter.class).value(), request.getFrontletParameters(), "frontlet");
        } else if (parameter.isAnnotationPresent(ModalParameter.class)) {
            return deserializeComponentParameter(parameter, request, postProcessingResults, parameter.getAnnotation(ModalParameter.class).value(), request.getModalParameters(), "modal");
        } else if (parameter.isAnnotationPresent(SharedValue.class)) {
            var key = parameter.getAnnotation(SharedValue.class).value();
            var sharedValue = controllerResult.getSharedValues().get(key);
            if (sharedValue == null) {
                if (isMandatory(parameter)) {
                    var defaultValue = createDefault(parameter);
                    controllerResult.getSharedValues().put(key, defaultValue);
                    return defaultValue;
                } else {
                    return null;
                }
            }
            return sharedValue;
        } else if (parameter.isAnnotationPresent(SessionStorage.class)) {
            var key = parameter.getAnnotation(SessionStorage.class).value();
            return storageParameter(key, request.getSessionStorageData(), request, postProcessingResults, controllerResult.getSessionStorage());
        } else if (parameter.isAnnotationPresent(LocalStorage.class)) {
            var key = parameter.getAnnotation(LocalStorage.class).value();
            return storageParameter(key, request.getLocalStorageData(), request, postProcessingResults, controllerResult.getLocalStorage());
        } else if (parameter.isAnnotationPresent(ClientState.class)) {
            var key = parameter.getAnnotation(ClientState.class).value();
            return storageParameter(key, request.getClientStateData(), request, postProcessingResults, controllerResult.getClientState());
        } else if (UserContext.class.isAssignableFrom(parameter.getType())) {
            return UserContext.getInstance();
        } else if (method.isAnnotationPresent(Action.class)
                && positionalParameterIndex >= 0
                && positionalParameterIndex < request.getActionArguments().size()) {
            var paramValue = request.getActionArguments().get(positionalParameterIndex);
            return deserializeParameter(paramValue, request, parameter, postProcessingResults);
        } else {
            throw new IllegalStateException(method + ": illegal parameter=" + parameter);
        }
    }

    void addParameterValueToResult(ControllerMethodResult controllerMethodResult, Object parameterValue, ClientRequest request) {
        if (parameter.isAnnotationPresent(FrontletParameter.class)) {
            addFrontletParameterValueToResult(controllerMethodResult, parameterValue, parameter.getAnnotation(FrontletParameter.class).value());
        } else if (parameter.isAnnotationPresent(ModalParameter.class)) {
            addModalParameterValueToResult(controllerMethodResult, parameterValue, parameter.getAnnotation(ModalParameter.class).value());
        } else if (parameter.isAnnotationPresent(FormData.class)) {
            controllerMethodResult.getFormData().put(parameter.getAnnotation(FormData.class).value(), parameterValue);
        } else if (parameter.isAnnotationPresent(QueryParameter.class)) {
            if (parameterValue != null) {
                controllerMethodResult.getUrlParameters().put(parameter.getAnnotation(QueryParameter.class).value(), parameterValue);
            }
        } else if (parameter.isAnnotationPresent(PathVariable.class)) {
            controllerMethodResult.getPathVariables().put(parameter.getAnnotation(PathVariable.class).value(), parameterValue);
        } else if (parameter.isAnnotationPresent(SessionStorage.class)) {
            controllerMethodResult.getSessionStorage().put(parameter.getAnnotation(SessionStorage.class).value(), parameterValue);
        } else if (parameter.isAnnotationPresent(LocalStorage.class)) {
            controllerMethodResult.getLocalStorage().put(parameter.getAnnotation(LocalStorage.class).value(), parameterValue);
        } else if (parameter.isAnnotationPresent(ClientState.class)) {
            controllerMethodResult.getClientState().put(parameter.getAnnotation(ClientState.class).value(), parameterValue);
        } else if (parameterValue instanceof ToastMessages toastMessages) {
            controllerMethodResult.getToastMessages().addAll(toastMessages.getMessages());
        }
    }

    private void addFrontletParameterValueToResult(ControllerMethodResult controllerMethodResult, Object parameterValue, String key) {
        if (key.isEmpty() && parameterValue instanceof Map<?, ?> map) {
            map.forEach((name, value) -> controllerMethodResult.getFrontletParameters().put(String.valueOf(name), value));
        } else if (!key.isEmpty()) {
            controllerMethodResult.getFrontletParameters().put(key, parameterValue);
        }
    }

    private void addModalParameterValueToResult(ControllerMethodResult controllerMethodResult, Object parameterValue, String key) {
        if (key.isEmpty() && parameterValue instanceof Map<?, ?> map) {
            map.forEach((name, value) -> controllerMethodResult.getModalParameters().put(String.valueOf(name), value));
        } else if (!key.isEmpty()) {
            controllerMethodResult.getModalParameters().put(key, parameterValue);
        }
    }

    private String requiredBy() {
        return " (required by " + method.getDeclaringClass().getName() + "." + method.getName() + ").";
    }

    private int actionArgumentIndex() {
        var actionParameter = parameter.getAnnotation(ActionParameter.class);
        if (actionParameter.index() == 0) {
            throw new IllegalStateException(method + ": @ActionParameter index is 1-based; use index=1 for the first action argument");
        }
        if (actionParameter.index() > 0) {
            return actionParameter.index() - 1;
        }
        if (positionalParameterIndex < 0) {
            throw new IllegalStateException(method + ": @ActionParameter must define value or index");
        }
        return positionalParameterIndex;
    }

    private void checkAuthenticated() {
        if (!UserContextImpl.getInstance().isAuthenticated()) {
            throw new AuthenticationException("User is not authenticated");
        }
    }

    private Object validateAndRetrieve(Supplier<Object> valueSupplier, String exceptionMessage) {
        var value = valueSupplier.get();
        if (value == null) {
            throw new IllegalStateException(exceptionMessage);
        }
        return value;
    }

    private Object deserializeFormDataParameter(Parameter parameter, ClientRequest request, PostProcessingResults postProcessingResults) throws IOException {
        var key = parameter.getAnnotation(FormData.class).value();
        var paramValue = request.getFormData() == null ? null : request.getFormData().get(key);
        if (paramValue == null) {
            if (!isMandatory(parameter)) return null;
            throw new IllegalStateException("No form data found for key " + key + requiredBy()
                    + " Place the action button or link inside <m:form binding=\"" + key + "\"> or the equivalent bound form.");
        }
        Object formData = deserializeParameter(paramValue, request, parameter, postProcessingResults);
        injectUploadedFiles(formData, postProcessingResults, key);
        return formData;
    }

    private Object uploadParameter(Parameter parameter, PostProcessingResults postProcessingResults) {
        Upload upload = parameter.getAnnotation(Upload.class);
        String fieldName = uploadFieldName(upload, parameter.getName());
        List<UploadedFile> files = RequestContext.getInstance().getRequest().getUploadedFiles(fieldName);
        validateUploadSize(upload, files, parameter, "/" + fieldName, postProcessingResults);
        return convertUploadValue(parameter.getType(), files);
    }

    private record UploadField(Field field, Upload upload, String name, boolean serverOnly) {}

    private static final ClassValue<List<UploadField>> UPLOADS = new ClassValue<>() {
        @Override
        protected List<UploadField> computeValue(Class<?> type) {
            var fields = new java.util.ArrayList<UploadField>();
            for (var field : FieldUtil.getAllFields(type)) {
                Upload upload = field.getAnnotation(Upload.class);
                if (upload != null) {
                    fields.add(new UploadField(field, upload, uploadFieldName(upload, field.getName()),
                            field.isAnnotationPresent(ServerOnly.class)));
                }
            }
            return List.copyOf(fields);
        }
    };

    private void injectUploadedFiles(Object formData, PostProcessingResults postProcessingResults, String formKey) {
        if (formData == null) {
            return;
        }
        var uploads = UPLOADS.get(formData.getClass());
        if (uploads.isEmpty()) return;
        for (var binding : uploads) {
            var field = binding.field();
            var files = RequestContext.getInstance().getRequest().getUploadedFiles(binding.name());
            if (binding.serverOnly()) {
                if (!files.isEmpty()) {
                    var context = new DeserializationContext("/" + formKey + "/" + field.getName(),
                            field, ServerOnly.class, UserContext.getInstance());
                    postProcessingResults.add(new AccessDeniedError(context, "Cannot upload a @ServerOnly field", false));
                }
                continue;
            }
            validateUploadSize(binding.upload(), files, field, "/" + formKey + "/" + field.getName(), postProcessingResults);
            FieldUtil.setFieldValue(formData, field, convertUploadValue(field.getType(), files));
        }
    }

    private static String uploadFieldName(Upload upload, String fallback) {
        if (upload.value() != null && !upload.value().isBlank()) {
            return upload.value();
        }
        return fallback;
    }

    private void validateUploadSize(Upload upload, List<UploadedFile> files, java.lang.reflect.AnnotatedElement target, String path, PostProcessingResults postProcessingResults) {
        long maxSize = upload.maxSize() >= 0 ? upload.maxSize() : uploadConfiguration.getMaxFileSize();
        for (UploadedFile file : files) {
            if (file.getSize() > maxSize) {
                postProcessingResults.add(uploadTooLargeError(target, path, file, maxSize));
            }
        }
    }

    private InvalidValueError uploadTooLargeError(java.lang.reflect.AnnotatedElement target, String path, UploadedFile file, long maxSize) {
        var error = new InvalidValueError(
                new DeserializationContext(path, target, Upload.class, UserContext.getInstance()),
                "validation.upload.max-size",
                "validation.upload.max-size.global",
                file.getFileName()
        );
        error.addMessageParameter("fileName", file.getFileName());
        error.addMessageParameter("maxSize", maxSize);
        error.addMessageParameter("size", file.getSize());
        return error;
    }

    private Object convertUploadValue(Class<?> targetType, List<UploadedFile> files) {
        if (Collection.class.isAssignableFrom(targetType)) {
            return files;
        }
        UploadedFile file = files.isEmpty() ? null : files.get(0);
        if (UploadedFile.class.equals(targetType)) {
            return file;
        }
        if (byte[].class.equals(targetType)) {
            return file == null ? null : file.getBytes();
        }
        if (String.class.equals(targetType)) {
            return file == null ? null : file.getUtf8Text();
        }
        throw new IllegalArgumentException("@Upload supports only UploadedFile, List<UploadedFile>, byte[], and String. Unsupported type: " + targetType.getName());
    }

    private Object deserializeUrlParameter(Parameter parameter, ClientRequest request, PostProcessingResults postProcessingResults) throws IOException {
        var key = parameter.getAnnotation(QueryParameter.class).value();
        var paramValue = request.getUrlParameters().get(key);
        if (!isMandatory(parameter) && paramValue == null) {
            return null;
        }
        if (String.class.equals(parameter.getType())) {
            return decodeUrlParameter(key, paramValue);
        }
        return deserializeParameter(paramValue, request, parameter, postProcessingResults);
    }

    private Object deserializePathVariable(Parameter parameter, ClientRequest request, PostProcessingResults postProcessingResults) throws IOException {
        var key = parameter.getAnnotation(PathVariable.class).value();
        if (isMandatory(parameter) && !request.getPathVariables().containsKey(key)) {
            throw new IllegalStateException("No path variable found for key " + key
                    + requiredBy() + " Match @PathVariable to the placeholder in the route and check the URL.");
        }
        var paramValue = request.getPathVariables().get(key);
        if (String.class.equals(parameter.getType())) {
            return decodeUrlParameter(key, paramValue);
        }
        return deserializeParameter(paramValue, request, parameter, postProcessingResults);
    }

    private String decodeUrlParameter(String key, String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decode URL parameter '" + key + "' with value '" + value + "'", e);
        }
    }

    private Object storageParameter(String key,
                                    Map<String, String> storageData,
                                    ClientRequest request,
                                    PostProcessingResults postProcessingResults,
                                    Map<String, Object> storageParameterValues) throws IOException {
        if (storageParameterValues.containsKey(key)) {
            return storageParameterValues.get(key);
        }
        var paramValue = storageData.get(key);
        if (paramValue == null) {
            if (!isMandatory(parameter)) {
                return null;
            }
            var defaultValue = createDefault(parameter);
            storageParameterValues.put(key, defaultValue);
            return defaultValue;
        }
        var value = deserializeParameter(paramValue, request, parameter, postProcessingResults);
        storageParameterValues.put(key, value);
        return value;
    }

    private Object deserializeActionParameter(Parameter parameter, ClientRequest request, PostProcessingResults postProcessingResults) throws IOException {
        var name = parameter.getAnnotation(ActionParameter.class).value();
        if (name.isEmpty()) {
            int index = actionArgumentIndex();
            var arguments = request.getActionArguments();
            if (index >= arguments.size()) {
                if (isMandatory(parameter)) {
                    throw new IllegalStateException("Missing action argument " + (index + 1) + " (1-based)" + requiredBy());
                }
                return null;
            }
            return deserializeParameter(arguments.get(index), request, parameter, postProcessingResults);
        }
        if (isMandatory(parameter) && !request.getActionParameters().containsKey(name)) {
            throw new IllegalStateException("No action parameter found for key " + name + requiredBy()
                    + " Check the m:parameter name on the action. Opening a frontlet or modal does not supply action parameters.");
        }
        return deserializeParameter(request.getActionParameters().get(name), request, parameter, postProcessingResults);
    }

    private Object deserializeComponentParameter(Parameter parameter, ClientRequest request, PostProcessingResults postProcessingResults, String key, Map<String, String> parameters, String source) throws IOException {
        if (key.isEmpty() && Map.class.isAssignableFrom(parameter.getType())) {
            return deserializeParameterMap(parameters);
        }
        if (isMandatory(parameter) && !parameters.containsKey(key)) {
            throw new IllegalStateException("No " + source + " parameter found for key " + key
                    + requiredBy() + " Check the m:parameter name on the " + source + " opener.");
        }
        var paramValue = parameters.get(key);
        return deserializeParameter(paramValue, request, parameter, postProcessingResults);
    }

    private Map<String, String> deserializeParameterMap(Map<String, String> parameters) {
        var result = new LinkedHashMap<String, String>();
        parameters.forEach((key, value) -> result.put(key, deserializeParameterMapValue(value)));
        return result;
    }

    private String deserializeParameterMapValue(String value) {
        if (value == null) {
            return null;
        }
        try {
            var element = JsonParser.parseString(value);
            if (element.isJsonPrimitive()) {
                return element.getAsString();
            }
            return element.toString();
        } catch (Exception e) {
            return value;
        }
    }

    private Object deserializeParameter(String jsonValue, ClientRequest request, Parameter parameter, PostProcessingResults postProcessingResults) throws IOException {
        if (!isMandatory(parameter) && jsonValue == null) {
            return null;
        }
        var userContext = UserContextImpl.getInstance();
        return deserializer.deserialize(jsonValue, parameter, userContext, postProcessingResults);
    }

    private boolean isMandatory(Parameter parameter) {
        return !parameter.isAnnotationPresent(NullAllowed.class);
    }


    private Object createDefault(Parameter parameter) {
        try {
            return ClassUtils.newInstance(parameter.getType());
        } catch (Exception e) {
            throw new IllegalStateException("Cannot create default instance of type " + parameter.getType());
        }
    }

}
