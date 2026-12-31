package dev.meak.context;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.RefreshEventPublisher;
import dev.meak.UserContextCreatedEvent;
import dev.meak.UserContextImpl;
import dev.meak.auth.LocalCredentialService;
import dev.meak.auth.UserAccount;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.auth.token.SecurityAttributes;
import dev.meak.http.RequestContext;
import dev.meak.http.RestControllerService;
import dev.meak.server.PageUtil;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;

import java.lang.annotation.Annotation;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public class IntegrationTestContext {

    @Getter
    private final AppContext appContext;
    private final UserAccount userAccount;
    private final String userPassword;
    private final BackendBridge backendBridge;
    private final TestClient primaryClient;
    private final List<TestClient> clients = new ArrayList<>();
    private boolean primaryClientOpened;

    static final Object SYNC_LOCK = new Object();

    public static Builder builder() {
        return new Builder();
    }

    IntegrationTestContext(Collection<String> packages, Collection<String> ignored, UserAccount userAccount, String userPassword, Collection<Object> singletons,
                           Collection<Class<? extends Annotation>> componentAnnotations,
                           Collection<Class<? extends Annotation>> beanMethodAnnotations,
                           Collection<Class<? extends Annotation>> beanInitAnnotations,
                           Collection<Class<? extends Annotation>> dependencyFieldAnnotations, Map<Class<?>, Object> mocks) {
        this.appContext = internalContext(packages, ignored, singletons, componentAnnotations, beanMethodAnnotations,
                beanInitAnnotations, dependencyFieldAnnotations, mocks);
        this.userAccount = userAccount;
        this.userPassword = userPassword;
        storeLoggedInUserCredentials();
        this.backendBridge = bridgeFor(userAccount);
        this.primaryClient = createClientFor(userAccount, backendBridge);
    }

    private BackendBridge bridgeFor(UserAccount account) {
        return new BackendBridge(appContext.getSingleton(RestControllerService.class),
                appContext.getSingleton(UserContextFaker.class), account);
    }

    private void wirePushEventSimulator(TestClient client, UserAccount account) {
        PushEventSimulator simulator = updateEventKey -> client.getTestEnvironment().getIntegrationTestScript()
                .getIntegrationTestFunctions()
                .getSimulatePushEvent()
                .execute(updateEventKey);
        appContext.getSingletons().stream()
                .filter(s -> s instanceof PushEventSimulatorAware)
                .map(s -> (PushEventSimulatorAware) s)
                .forEach(aware -> {
                    if (aware instanceof TestRefreshEventPublisher publisher) {
                        publisher.register(simulator, account, () -> client.getLocalStorage().getItem("meak.clientId"));
                    } else {
                        aware.setPushEventSimulator(simulator);
                    }
                });
    }

    /**
     * Create an independent browser sharing application beans with the other clients.
     * Each request uses this account (null for a guest), without storing credentials.
     */
    public TestClient createClient(UserAccount account) {
        synchronized (SYNC_LOCK) {
            return createClientFor(account, bridgeFor(account));
        }
    }

    private TestClient createClientFor(UserAccount account, BackendBridge backendBridge) {
        var environment = new IntegrationTestEnvironment(backendBridge);
        environment.getIntegrationTestScript().reset();
        var client = new TestClient(appContext, environment);
        clients.add(client);
        wirePushEventSimulator(client, account);
        return client;
    }

    private TestClient nextClient() {
        if (!primaryClientOpened) {
            primaryClientOpened = true;
            return primaryClient;
        }
        return createClient(userAccount);
    }

    public TestClient openPage(String uri, Map<String, Object> parameters) {
        synchronized (SYNC_LOCK) {
            if (!parameters.isEmpty()) {
                int fragment = uri.indexOf('#');
                String base = fragment < 0 ? uri : uri.substring(0, fragment);
                String separator = !base.contains("?") ? "?" : base.endsWith("?") || base.endsWith("&") ? "" : "&";
                String query = parameters.entrySet().stream()
                        .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                                + URLEncoder.encode(String.valueOf(e.getValue()), StandardCharsets.UTF_8))
                        .collect(Collectors.joining("&"));
                uri = base + separator + query + uri.substring(base.length());
            }
            var client = nextClient();
            client.getTestEnvironment().openPage(uri);
            return client;
        }
    }

    public TestClient openPage(String uri) {
        return openPage(uri, Collections.emptyMap());
    }


    public TestClient openPage(Class<?> pageController) {
        return openPage(PageUtil.getUrl(pageController), Collections.emptyMap());
    }

    /**
     * Simulates a refresh event for all open test clients.
     *
     * <p>Returns the most recently opened client so the test can immediately inspect the
     * updated DOM state after the refresh event has been processed.
     *
     * @param updateEventKey the event key, e.g. "gameUpdated"
     * @return the updated DOM state
     */
    public TestClient simulatePushEvent(String updateEventKey) {
        synchronized (SYNC_LOCK) {
            if (clients.isEmpty()) {
                throw new IllegalStateException("No test client available. Call openPage(...) before simulating refresh events.");
            }
            clients.forEach(client -> client.getTestEnvironment()
                    .getIntegrationTestScript()
                    .getIntegrationTestFunctions()
                    .getSimulatePushEvent()
                    .execute(updateEventKey));
            return clients.get(clients.size() - 1);
        }
    }

    public LocalStorage getLocalStorage() {
        return primaryClient.getLocalStorage();
    }

    public SessionStorage getSessionStorage() {
        return primaryClient.getSessionStorage();
    }

    public JavascriptResponse invokeBackend(String httpMethod, String uri) {
        return invokeBackend(httpMethod, uri, Collections.emptyMap(), null);
    }

    public JavascriptResponse invokeBackend(String httpMethod, String uri, Map<String, String> headers) {
        return invokeBackend(httpMethod, uri, headers, null);
    }

    public JavascriptResponse invokeBackend(String httpMethod, String uri, Map<String, String> headers, String body) {
        synchronized (SYNC_LOCK) {
            return backendBridge.invokeBackend(httpMethod, uri, headers, body);
        }
    }

    public <T> T getSingleton(Class<T> type) {
        return appContext.getSingleton(type);
    }

    public <T> Optional<T> getOptionalSingleton(Class<T> type) {
        return appContext.getOptionalSingleton(type);
    }

    //@Override
    public Collection<Object> getSingletons() {
        return appContext.getSingletons();
    }

    //@Override
    public Collection<Object> getSingletons(Class<?> type) {
        return appContext.getSingletons().stream().filter(type::isInstance).toList();
    }

    private AppContext internalContext(Collection<String> packages, Collection<String> ignored, Collection<Object> singletons,
                                       Collection<Class<? extends Annotation>> componentAnnotations,
                                       Collection<Class<? extends Annotation>> beanMethodAnnotations,
                                       Collection<Class<? extends Annotation>> beanInitAnnotations,
                                       Collection<Class<? extends Annotation>> dependencyFieldAnnotations, Map<Class<?>, Object> mocks) {
        var builder = new AppContextBuilderImpl() {
            @Override
            protected PackageScanResult scanResult(Annotations annotations) {
                var result = super.scanResult(annotations);
                if (!ignored.isEmpty()) {
                    result.getAnnotatedComponentClasses().removeIf(this::excluded);
                    result.getProxyInterfacesByFactory().values().forEach(types -> types.removeIf(this::excluded));
                    result.getProxyInterfacesByFactory().values().removeIf(Collection::isEmpty);
                }
                return result;
            }

            private boolean excluded(Class<?> type) {
                String name = type.getPackageName();
                return ignored.stream().anyMatch(pkg -> name.equals(pkg) || name.startsWith(pkg + "."));
            }
        }.withStrictFields();
        mocks.forEach(builder::withOverride);
        builder.withMeak()
                .withSingleton(new UserContextFaker());
        componentAnnotations.forEach(builder::withComponentAnnotation);
        beanMethodAnnotations.forEach(builder::withBeanMethodAnnotation);
        beanInitAnnotations.forEach(builder::withBeanInitAnnotation);
        dependencyFieldAnnotations.forEach(builder::withDependencyFieldAnnotation);
        var provided = new ArrayList<>(singletons);
        provided.addAll(mocks.values());
        if (!containsUserAccountService(provided)) {
            builder.withSingletonClass(TestUserAccountService.class);
        }
        if (!containsLocalCredentialService(provided)) {
            builder.withSingletonClass(TestLocalCredentialService.class);
        }
        if (provided.stream().noneMatch(singleton -> RefreshEventPublisher.class.isAssignableFrom(
                singleton instanceof Class<?> type ? type : singleton.getClass()))) {
            builder.withSingletonClass(TestRefreshEventPublisher.class);
        }
        for (var s : singletons) {
            if (s instanceof Class<?> clazz) {
                builder.withSingletonClass(clazz);
            } else {
                builder.withSingleton(s);
            }
        }
        packages.forEach(builder::withPackage);
        return builder.build();
    }

    private boolean containsUserAccountService(Collection<Object> singletons) {
        return singletons.stream().anyMatch(singleton -> {
            if (singleton instanceof Class<?> clazz) {
                return UserAccountService.class.isAssignableFrom(clazz);
            }
            return singleton instanceof UserAccountService<?>;
        });
    }

    private boolean containsLocalCredentialService(Collection<Object> singletons) {
        return singletons.stream().anyMatch(singleton -> {
            if (singleton instanceof Class<?> clazz) {
                return LocalCredentialService.class.isAssignableFrom(clazz);
            }
            return singleton instanceof LocalCredentialService;
        });
    }

    private void storeLoggedInUserCredentials() {
        if (userAccount == null || userPassword == null) {
            return;
        }
        appContext.getOptionalSingleton(UserAccountService.class)
                .ifPresent(service -> ((UserAccountService<UserAccount>) service).saveUserAccount(userAccount));
        appContext.getOptionalSingleton(LocalCredentialService.class)
                .ifPresent(service -> service.setPassword(userAccount.getUserId(), userPassword));
    }

    @SuppressWarnings("unused")
    public static class Builder {

        private final Collection<Object> singletons = new HashSet<>();
        private final Collection<String> packages = new HashSet<>();
        private final Collection<String> ignorePackages = new HashSet<>();
        private final Collection<Class<? extends Annotation>> componentAnnotations = new HashSet<>();
        private final Collection<Class<? extends Annotation>> beanMethodAnnotations = new HashSet<>();
        private final Collection<Class<? extends Annotation>> beanInitAnnotations = new HashSet<>();
        private final Collection<Class<? extends Annotation>> dependencyFieldAnnotations = new HashSet<>();
        private UserAccount userAccount;
        private String userPassword;

        public Builder withSingleton(Object o) {
            singletons.add(o);
            return this;
        }

        /**
         * Registers a class as a singleton. The class is instantiated by the DI container,
         * so constructor injection, {@code @Inject} fields and {@code @Init} methods all work.
         */
        public Builder withSingleton(Class<?> clazz) {
            singletons.add(clazz);
            return this;
        }

        private final Map<Class<?>, Object> mocks = new LinkedHashMap<>();

        /** Supply a mock, replacing one matching bean if present. Multiple matches are ambiguous. */
        public Builder withMock(Object mock) {
            var instance = mock instanceof Class<?> type ? org.mockito.Mockito.mock(type) : mock;
            return withMock(TestContextBuilder.mockType(instance), instance);
        }

        /** Explicit target type for a manually supplied test double. */
        public Builder withMock(Class<?> type, Object mock) {
            if (!type.isInstance(mock) || mocks.putIfAbsent(type, mock) != null) {
                throw new IllegalArgumentException("Invalid or duplicate mock for " + type.getName());
            }
            return this;
        }

        public IntegrationTestContext build() {
            return new IntegrationTestContext(packages, ignorePackages, userAccount, userPassword, singletons, componentAnnotations,
                    beanMethodAnnotations, beanInitAnnotations, dependencyFieldAnnotations, mocks);
        }

        public Builder withPackage(String packageName) {
            packages.add(packageName);
            return this;
        }

        public Builder withBasePackageClass(Class<?> type) {
            packages.add(type.getPackageName());
            return this;
        }

        /** Excludes the package and its subpackages from discovery. Explicit singletons are retained. */
        public Builder withoutPackage(String packageName) {
            ignorePackages.add(packageName);
            return this;
        }

        public Builder withoutBasePackageClass(Class<?> type) {
            ignorePackages.add(type.getPackageName());
            return this;
        }

        /**
         * Adds an annotation that marks scanned classes as MEAK context components.
         */
        public Builder withComponentAnnotation(Class<? extends Annotation> annotation) {
            componentAnnotations.add(annotation);
            return this;
        }

        /**
         * Adds an annotation that marks methods as bean factory methods.
         */
        public Builder withBeanMethodAnnotation(Class<? extends Annotation> annotation) {
            beanMethodAnnotations.add(annotation);
            return this;
        }

        /**
         * Adds an annotation that marks methods as initialization callbacks.
         */
        public Builder withBeanInitAnnotation(Class<? extends Annotation> annotation) {
            beanInitAnnotations.add(annotation);
            return this;
        }

        /**
         * Adds an annotation that marks fields as dependency injection points.
         */
        public Builder withDependencyFieldAnnotation(Class<? extends Annotation> annotation) {
            dependencyFieldAnnotations.add(annotation);
            return this;
        }

        /** Simulate the authenticated principal without writing an account or credentials. */
        public Builder withLoggedInUser(UserAccount userAccount) {
            return withLoggedInUser(userAccount, null);
        }

        /**
         * A non-null password also seeds the configured UserAccountService and LocalCredentialService.
         * Use the one-argument overload for authorization tests, especially with read-only accounts.
         */
        public Builder withLoggedInUser(UserAccount userAccount, String userPassword) {
            this.userAccount = userAccount;
            this.userPassword = userPassword;
            return this;
        }

        private static void bindUser(UserAccountImpl userAccount) {
            RequestContext.getInstance();
        }
    }

    static class UserContextFaker {
        private final ThreadLocal<UserAccount> active = new ThreadLocal<>();

        void runAs(UserAccount account, Runnable request) {
            var previous = active.get();
            active.set(account);
            try {
                request.run();
            } finally {
                if (previous == null) active.remove();
                else active.set(previous);
            }
        }

        @EventListener
        public void onUserContextCreated(UserContextCreatedEvent event) {
            var userAccount = active.get();
            if (userAccount == null) {
                return;
            }
            ((UserContextImpl) event.getUserContext()).setSecurityAttributes(new TestSecurityAttributes(userAccount));

        }
    }

    @RequiredArgsConstructor
    static class TestSecurityAttributes implements SecurityAttributes {

        private final UserAccount userAccount;

        @Override
        public String getUserId() {
            return userAccount.getUserId();
        }

        @Override
        public Set<String> getRoles() {
            return userAccount.getRoles();
        }

        @Override
        public void setUserId(String userId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setRoles(Set<String> roles) {
            throw new UnsupportedOperationException();
        }
    }


}
