package dev.meak.server;

import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.ClientState;
import dev.meak.UserContextImpl;
import dev.meak.Frontlet;
import dev.meak.LocalStorage;
import dev.meak.Modal;
import dev.meak.ModelDataLoad;
import dev.meak.SessionStorage;
import dev.meak.auth.AuthenticationException;
import dev.meak.security.SecurityUtil;
import dev.meak.validation.ValidationFailedException;
import dev.meak.validation.ValidatorMessages;

import java.util.*;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class ControllerWrapper {

    /**
     * ID of the component. In case of page, it's an url. For frontlets, it's
     * the classes simple name or custom key.
     */
    private String id;

    /**
     * The wrapped instance.
     */
    private Object controller;

    private Collection<ControllerMethod> sharedValueMethods;
    private Collection<ControllerMethod> modelMethods;
    private Map<String, ControllerMethod> actionMethods;
    private Collection<ControllerMethod> formDataMethods;
    private Collection<ControllerMethod> storageOnlyMethods;
    private Collection<ControllerMethod> allStorageMethods;
    private Collection<ControllerMethod> titleOnlyMethods;
    private ControllerResultMapper controllerResultMapper;

    void invokeGetModelMethods(ClientRequest request, ControllerResult controllerResult) {
        invokeGetModelMethods(request, controllerResult, Set.of(), ModelDataLoad.INITIAL);
    }

    void invokeGetModelMethods(ClientRequest request, ControllerResult controllerResult, Set<String> modelDataKeysToKeep) {
        invokeGetModelMethods(request, controllerResult, modelDataKeysToKeep, ModelDataLoad.INITIAL);
    }

    void invokeGetModelMethods(ClientRequest request, ControllerResult controllerResult, Set<String> modelDataKeysToKeep, ModelDataLoad load) {
        SecurityUtil.checkRoles(controller.getClass(), UserContextImpl.getInstance());
        var methodsToExecute = new ArrayList<>(modelMethods);
        methodsToExecute.addAll(storageOnlyMethods);
        methodsToExecute.addAll(titleOnlyMethods);
        var methods = MethodSorter.sortMethods(methodsToExecute, sharedValueMethods);
        methods.stream()
                .filter(m -> m.getModelDataKey().isEmpty() || m.shouldLoadModelData(load))
                .filter(m -> !m.getModelDataKey().map(modelDataKeysToKeep::contains).orElse(false))
                .filter(m -> !storageValueAlreadyReturned(m, controllerResult))
                .forEach(m -> invokeModelDataMethod(request, controllerResult, m));
    }

    void invokeStorageMethods(ClientRequest request, ControllerResult controllerResult) {
        SecurityUtil.checkRoles(controller.getClass(), UserContextImpl.getInstance());
        var methods = MethodSorter.sortMethods(allStorageMethods, sharedValueMethods);
        methods.stream()
                .filter(m -> !storageValueAlreadyReturned(m, controllerResult))
                .forEach(m -> invokeModelDataMethod(request, controllerResult, m));
    }

    private boolean storageValueAlreadyReturned(ControllerMethod method, ControllerResult controllerResult) {
        var javaMethod = method.getMethod();
        return javaMethod.isAnnotationPresent(SessionStorage.class)
                && controllerResult.getSessionStorage().containsKey(javaMethod.getAnnotation(SessionStorage.class).value())
                || javaMethod.isAnnotationPresent(LocalStorage.class)
                && controllerResult.getLocalStorage().containsKey(javaMethod.getAnnotation(LocalStorage.class).value())
                || javaMethod.isAnnotationPresent(ClientState.class)
                && controllerResult.getClientState().containsKey(javaMethod.getAnnotation(ClientState.class).value());
    }

    void invokeFormDataMethods(ClientRequest request, ControllerResult controllerResult) {
        SecurityUtil.checkRoles(controller.getClass(), UserContextImpl.getInstance());
        var formBinding = request.getFormBinding();
        var formMethods = formBinding == null || formBinding.isBlank()
                ? formDataMethods
                : formDataMethods.stream()
                .filter(method -> method.getFormDataKey().map(formBinding::equals).orElse(false))
                .collect(Collectors.toSet());
        var methods = MethodSorter.sortMethods(formMethods, sharedValueMethods);
        methods.stream()
                .filter(m -> m.shouldLoadFormData(request.getLoad()))
                .forEach(m -> invokeModelDataMethod(request, controllerResult, m));
    }

    private RuntimeException missingAction(ClientRequest request) {
        return new RuntimeException("No action-method found for action " + request.getAction()
                + " in controller " + controller.getClass().getName()
                + ". Check the action name in the template and the @Action method on this controller.");
    }

    void invokeActionMethod(ClientRequest request, ControllerResult controllerResult) {
        SecurityUtil.checkRoles(controller.getClass(), UserContextImpl.getInstance());
        var method = actionMethods.get(request.getAction());
        if (method == null) {
            throw missingAction(request);
        }
        var methods = MethodSorter.sortMethods(Set.of(method), sharedValueMethods);
        methods.forEach(m -> {
            if (m.equals(method)) {
                invokeActionMethod(request, controllerResult, m);
            } else {
                invokeModelDataMethod(request, controllerResult, m); // TODO Schrott ?
            }
        });
    }

    void invokeRouteMethod(ClientRequest request, ControllerResult controllerResult, ControllerMethod method) {
        SecurityUtil.checkRoles(controller.getClass(), UserContextImpl.getInstance());
        var methods = MethodSorter.sortMethods(Set.of(method), sharedValueMethods);
        methods.forEach(m -> {
            if (m.equals(method)) {
                invokeNavigationMethod(request, controllerResult, m, "route");
            } else {
                invokeModelDataMethod(request, controllerResult, m);
            }
        });
    }

    boolean isFrontletController() {
        return controller.getClass().isAnnotationPresent(Frontlet.class);
    }

    boolean isModalController() {
        return controller.getClass().isAnnotationPresent(Modal.class);
    }

    Class<?> getControllerClass() {
        return controller.getClass();
    }

    private void invokeModelDataMethod(ClientRequest request, ControllerResult controllerResult, ControllerMethod method) {
        try {
            var sharedValueKey = method.getReturnValueSharedValueKey();
            if (sharedValueKey != null && controllerResult.getSharedValues().containsKey(sharedValueKey)) {
                return;
            }
            var controllerMethodResult = method.invoke(request, controller, controllerResult);
            if (controllerMethodResult.isValidationFailed()) {
                // these validation errors are unexpected, so we throw an exception
                throw exceptionForValidationErrors(controllerMethodResult.getValidatorMessages());
            }
            controllerResultMapper.mapMethodResultToControllerResult(controllerMethodResult, controllerResult);
        } catch (AuthenticationException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke model-method " + method, e);
        }
    }

    private void invokeActionMethod(ClientRequest request, ControllerResult controllerResult, ControllerMethod method) {
        if (method == null) {
            throw missingAction(request);
        }
        invokeNavigationMethod(request, controllerResult, method, "action");
    }

    private void invokeNavigationMethod(ClientRequest request, ControllerResult controllerResult, ControllerMethod method, String kind) {
        try {
            var controllerMethodResult = method.invoke(request, controller, controllerResult);
            if (controllerMethodResult.getNextURL() != null) {
                controllerResult.setActionProcessing(ActionProcessing.PAGE);
            } else if (controllerMethodResult.getNextFrontletId() != null) {
                controllerResult.setActionProcessing(ActionProcessing.FRONTLET);
            } else if (controllerMethodResult.getNextModalId() != null
                    || controllerMethodResult.isCloseModal()
                    || controllerMethodResult.isReloadModalParent()) {
                controllerResult.setActionProcessing(ActionProcessing.MODAL);
            }
            controllerResultMapper.mapMethodResultToControllerResult(controllerMethodResult, controllerResult);
        } catch (AuthenticationException e) {
            throw e;
        } catch (ValidationFailedException e) {
            // The action threw before returning its method result. Preserve the opener's
            // parameters for the same model reload as an annotation-based rejection.
            var rejected = new ControllerMethodResult();
            method.getControllerMethodResultMapper().mapRequestToResult(request, rejected);
            controllerResultMapper.mapMethodResultToControllerResult(rejected, controllerResult);
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke " + kind + "-method: " + method, e);
        }
    }


    /**
     * @param validatorMessages
     * @return a RuntimeException with a message containing all validation errors
     */
    private RuntimeException exceptionForValidationErrors(ValidatorMessages validatorMessages) {
        // TODO
        return new RuntimeException("Errors occurred: ");

    }


    static class MethodSorter {
        public static List<ControllerMethod> sortMethods(Collection<ControllerMethod> mandatoryMethods, Collection<ControllerMethod> conditionalMethods) {
            Map<String, ControllerMethod> providedBy = new HashMap<>();
            for (ControllerMethod method : conditionalMethods) {
                String sharedValue = method.getReturnValueSharedValueKey();
                if (sharedValue != null) {
                    providedBy.put(sharedValue, method);
                }
            }
            Set<ControllerMethod> allRequired = new HashSet<>();
            for (ControllerMethod method : mandatoryMethods) {
                allRequired.add(method);
                allRequired.addAll(resolveDependencies(method, providedBy));
            }
            Set<ControllerMethod> needed = allRequired.stream()
                    .flatMap(m -> m.getParameterSharedValueKeys().stream())
                    .map(providedBy::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            for (ControllerMethod method : needed) {
                allRequired.add(method);
                allRequired.addAll(resolveDependencies(method, providedBy));
            }
            return topologicalSort(allRequired, providedBy);
        }

        private static Set<ControllerMethod> resolveDependencies(ControllerMethod method, Map<String, ControllerMethod> providedBy) {
            Set<ControllerMethod> deps = new HashSet<>();
            for (String sharedValue : method.getParameterSharedValueKeys()) {
                ControllerMethod provider = providedBy.get(sharedValue);
                if (provider != null) {
                    deps.add(provider);
                    deps.addAll(resolveDependencies(provider, providedBy));
                }
            }
            return deps;
        }

        private static List<ControllerMethod> topologicalSort(Set<ControllerMethod> methods, Map<String, ControllerMethod> providedBy) {
            Map<ControllerMethod, Set<ControllerMethod>> graph = new HashMap<>();
            for (ControllerMethod m : methods) {
                graph.put(m, resolveDependencies(m, providedBy));
            }
            List<ControllerMethod> result = new ArrayList<>();
            Set<ControllerMethod> visited = new HashSet<>();
            Set<ControllerMethod> visiting = new HashSet<>();
            for (ControllerMethod m : methods) {
                if (!visited.contains(m)) {
                    dfs(m, graph, visited, visiting, result);
                }
            }
            return result;
        }

        private static void dfs(ControllerMethod current, Map<ControllerMethod, Set<ControllerMethod>> graph,
                                Set<ControllerMethod> visited, Set<ControllerMethod> visiting,
                                List<ControllerMethod> result) {
            if (visiting.contains(current)) {
                throw new IllegalStateException("Cycle detected");
            }
            if (visited.contains(current)) return;
            visiting.add(current);
            for (ControllerMethod dep : graph.getOrDefault(current, Collections.emptySet())) {
                dfs(dep, graph, visited, visiting, result);
            }
            visiting.remove(current);
            visited.add(current);
            result.add(current);
        }
    }
}
