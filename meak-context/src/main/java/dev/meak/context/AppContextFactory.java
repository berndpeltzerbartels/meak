package dev.meak.context;

import lombok.extern.slf4j.Slf4j;
import dev.meak.utils.lang.ClassUtils;
import dev.meak.utils.lang.FieldUtil;
import dev.meak.utils.lang.MethodUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
class AppContextFactory implements SingletonCreationListener {
    private final List<SingletonProducer> singletonProducers = new ArrayList<>();
    private final List<SingletonConsumer> singletonConsumers = new ArrayList<>();
    private final List<MultiValueConsumer> multiValueConsumers = new ArrayList<>();
    private final Set<SingletonProducer> initialProducers = new HashSet<>();
    private final List<Object> singletons = new ArrayList<>();
    private final List<Object> additionalSingletons;
    private final Class<?>[] additionalSingletonClasses;
    private final ParameterFactory parameterFactory = new ParameterFactory();
    private final Annotations annotations;
    private final Class<?>[] annotatedComponentClasses;
    private final PackageScanResult scanResult;
    private final EventDispatcher eventDispatcher = new EventDispatcher();
    private final Scheduler scheduler = new Scheduler();
    private final BeanOverrides overrides;
    private final Collection<Object> replacements;
    private AopProxyFactory aopProxyFactory;

    AppContextFactory(List<Object> additionalSingletons,
                      Class<?>[] additionalSingletonClasses,
                      PackageScanResult scanResult, Map<Class<?>, Object> replacements) {
        this.overrides = new BeanOverrides(replacements);
        this.replacements = replacements.values();
        this.additionalSingletons = additionalSingletons;
        this.additionalSingletonClasses = additionalSingletonClasses;
        this.annotations = scanResult.getAnnotations();
        this.scanResult = scanResult;
        this.annotatedComponentClasses = scanResult.getAnnotatedComponentClasses().toArray(Class[]::new);
    }

    public AppContext createContext(boolean strictFields) {
        long t0 = System.currentTimeMillis();
        var context = new AppContextImpl(singletons);
        aopProxyFactory = new AopProxyFactory(context);
        var eventEmitter = new EventEmitterImpl(eventDispatcher);
        additionalSingletons.add(context);
        additionalSingletons.add(eventEmitter);
        additionalSingletons.add(scheduler);
        evaluateAnnotatedComponents();
        evaluateAdditionalSingletonClasses();
        evaluateAdditionalSingletons();
        // Replacement instances are already complete. Never scan mock methods or invoke their lifecycle.
        replacements.forEach(this::registerInstance);
        long t1 = System.currentTimeMillis();
        log.info("Evaluating singletons took {} ms", t1 - t0);
        removeDefaultProducersIfNonDefaultExists();
        long t1a = System.currentTimeMillis();
        log.info("Removing default producers took {} ms", t1a - t1);
        mapProducers();
        long t2 = System.currentTimeMillis();
        log.info("Mapping producers took {} ms", t2 - t1);
        createSingletons();
        long t3 = System.currentTimeMillis();
        log.info("Creating singletons took {} ms", t3 - t2);
        finalizeSingletonInitialization();
        if (strictFields) {
            for (var consumer : singletonConsumers) {
                if (consumer instanceof SimpleDependencyField field) field.validateInjection();
            }
        }
        long t4 = System.currentTimeMillis();
        log.info("Finalizing singletons took {} ms", t4 - t3);
        context.lockModification();
        long t5 = System.currentTimeMillis();
        log.info("Context lock took {} ms", t5 - t3);
        scheduler.start();
        eventEmitter.emitEvent(new AppContextInitializedEvent(context));
        return context;
    }

    private void finalizeSingletonInitialization() {
        singletonConsumers.stream()
                .filter(SingletonWrapper.class::isInstance)
                .map(SingletonWrapper.class::cast)
                .forEach(SingletonWrapper::doFinalize);

        List<SingletonProducer> uninvokedProducers = singletonProducers.stream()
                .filter(producer -> !producer.isInvoked())
                .collect(Collectors.toList());

        // In AppContextFactory.java, innerhalb von finalizeSingletonInitialization()

        if (!uninvokedProducers.isEmpty()) {
            // Übergebe alle Producer, damit der Analyzer die gesamte Abhängigkeitskarte hat
            String errorMessage = new UnresolvedDependencyAnalyzer(uninvokedProducers, singletonProducers).analyze();
            throw new IllegalStateException(errorMessage);
        }
    }


    private void createSingletons() {
        for (var i = 0; i < multiValueConsumers.size(); i++) {
            var consumer = multiValueConsumers.get(i);
            if (consumer.getProducerCount().get() == 0) {
                consumer.notifyParent();
            }
        }
        var producers = new ArrayList<>(initialProducers);
        for (var i = 0; i < producers.size(); i++) {
            var producer = producers.get(i);
            producer.invoke();
        }
    }

    private void mapProducers() {
        for (var i = 0; i < singletonConsumers.size(); i++) {
            var consumer = singletonConsumers.get(i);
            if (consumer instanceof MultiValueConsumer) {
                multiValueConsumers.add((MultiValueConsumer) consumer);
                mapProducersForMultiValueConsumer(consumer);
            } else {
                mapProducersForSingleValueConsumer(consumer);
            }
        }
    }

    private void mapProducersForMultiValueConsumer(SingletonConsumer consumer) {
        for (var j = 0; j < singletonProducers.size(); j++) {
            var producer = singletonProducers.get(j);
            if (consumer.isConsumerFor(producer.getSingletonClass())) {
                consumer.mapProducer(producer);
                producer.addConsumer(consumer);
                if (producer instanceof SingletonCreationListener) {
                    producer.addListener(this);
                }
            }
        }
    }

    private void mapProducersForSingleValueConsumer(SingletonConsumer consumer) {
        var matchingProducers = new ArrayList<SingletonProducer>();
        var matchingDefaultProducers = new ArrayList<SingletonProducer>();
        for (var j = 0; j < singletonProducers.size(); j++) {
            var producer = singletonProducers.get(j);
            if (consumer.isConsumerFor(producer.getSingletonClass())) {
                if (isDefaultProducer(producer)) {
                    matchingDefaultProducers.add(producer);
                } else {
                    matchingProducers.add(producer);
                }
            }
        }
        List<SingletonProducer> producersToUse = matchingProducers.isEmpty() ? matchingDefaultProducers : matchingProducers;
        for (var producer : producersToUse) {
            consumer.mapProducer(producer);
            producer.addConsumer(consumer);
            if (producer instanceof SingletonCreationListener) {
                producer.addListener(this);
            }
        }
    }

    private boolean isDefaultProducer(SingletonProducer producer) {
        if (producer instanceof SingletonConstructor constructor) {
            return constructor.getSingletonClass().isAnnotationPresent(DefaultComponent.class);
        }
        if (producer instanceof BeanCreationMethod beanMethod) {
            return beanMethod.getParent().getBeanClass().isAnnotationPresent(DefaultComponent.class);
        }
        return false;
    }

    private void removeDefaultProducersIfNonDefaultExists() {
        var producersByType = new HashMap<Class<?>, List<SingletonProducer>>();

        for (var producer : singletonProducers) {
            for (var type : producerTypes(producer)) {
                producersByType.computeIfAbsent(type, k -> new ArrayList<>()).add(producer);
            }
        }

        // Für jeden Typ: Wenn non-default existiert, entferne alle defaults
        var producersToRemove = new HashSet<SingletonProducer>();
        var constructorsToRemove = new HashSet<SingletonConstructor>();
        for (var entry : producersByType.entrySet()) {
            var producers = entry.getValue();
            var hasNonDefault = producers.stream().anyMatch(p -> !isDefaultProducer(p));
            if (hasNonDefault) {
                producers.stream()
                    .filter(this::isDefaultProducer)
                    .forEach(p -> {
                        producersToRemove.add(p);
                        if (p instanceof SingletonConstructor constructor) {
                            constructorsToRemove.add(constructor);
                        }
                    });
            } else {
                var hasAdditionalDefault = producers.stream().anyMatch(this::isAdditionalDefaultProducer);
                if (hasAdditionalDefault) {
                    producers.stream()
                            .filter(this::isDefaultProducer)
                            .filter(p -> !isAdditionalDefaultProducer(p))
                            .forEach(p -> {
                                producersToRemove.add(p);
                                if (p instanceof SingletonConstructor constructor) {
                                    constructorsToRemove.add(constructor);
                                }
                            });
                }
            }
        }

        // Entferne auch alle BeanMethods von entfernten Constructors
        for (var producer : new ArrayList<>(singletonProducers)) {
            if (producer instanceof BeanCreationMethod beanMethod) {
                if (constructorsToRemove.stream()
                        .anyMatch(c -> c.getSingletonClass().equals(beanMethod.getParent().getBeanClass()))) {
                    producersToRemove.add(producer);
                }
            }
        }

        // A resolved parameter can invoke its producer directly. Detach the
        // removed producers' own parameters before wiring any dependencies.
        Set<SingletonConsumer> removedParameters = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var producer : producersToRemove) {
            if (producer instanceof SingletonProducerImpl executable) {
                removedParameters.addAll(executable.getParameters());
            }
        }
        singletonConsumers.removeIf(removedParameters::contains);
        singletonProducers.removeAll(producersToRemove);
        initialProducers.removeAll(producersToRemove);
        producersToRemove.stream()
                .filter(BeanCreationMethod.class::isInstance)
                .map(BeanCreationMethod.class::cast)
                .forEach(beanMethod -> beanMethod.getParent().getBeanCreationMethods().remove(beanMethod));

        if (!producersToRemove.isEmpty()) {
            log.info("Removed {} default component producer(s) because non-default implementations exist",
                producersToRemove.size());
        }
    }

    private Set<Class<?>> producerTypes(SingletonProducer producer) {
        Class<?> producedClass = producer.getSingletonClass();
        var types = new HashSet<Class<?>>();
        types.add(producedClass);
        types.addAll(ClassUtils.getAllInterfaces(producedClass));
        for (Class<?> superClass : ClassUtils.getSuperClasses(producedClass)) {
            if (!superClass.equals(Object.class)) {
                types.add(superClass);
            }
        }
        return types;
    }

    private boolean isAdditionalDefaultProducer(SingletonProducer producer) {
        return producer instanceof SingletonConstructor constructor
                && constructor.isAdditionalClass()
                && isDefaultProducer(producer);
    }

    private void evaluateAnnotatedComponents() {
        var explicitlyRegisteredClasses = Set.of(additionalSingletonClasses);
        for (var componentClass : annotatedComponentClasses) {
            if (!explicitlyRegisteredClasses.contains(componentClass) && !replacedClass(componentClass)) {
                evaluate(new SingletonWrapper(componentClass, false, aopProxyFactory));
            }
        }
    }

    private boolean replacedClass(Class<?> type) {
        return overrides.replaces(type, type, type.isAnnotationPresent(DefaultComponent.class));
    }

    private void evaluateAdditionalSingletonClasses() {
        for (var i = 0; i < additionalSingletonClasses.length; i++) {
            if (replacedClass(additionalSingletonClasses[i])) continue;
            evaluate(new SingletonWrapper(additionalSingletonClasses[i], true, aopProxyFactory));
        }
    }

    private void evaluateAdditionalSingletons() {
        for (var i = 0; i < additionalSingletons.size(); i++) {
            evaluateAdditionalSingleton(additionalSingletons.get(i));

        }
    }

    private void registerInstance(Object singleton) {
        var additionalSingleton = new AdditionalSingleton(singleton);
        additionalSingleton.addListener(this);
        singletonProducers.add(additionalSingleton);
        initialProducers.add(additionalSingleton);
    }

    private void evaluateAdditionalSingleton(Object singleton) {
        if (overrides.replaces(singleton.getClass(), singleton.getClass(), false)) return;
        registerInstance(singleton);
        var singletonWrapper = new SingletonWrapper(singleton.getClass(), true, aopProxyFactory);
        singletonConsumers.add(singletonWrapper);
        var dependencyFields = unassignedDependencyFields(singleton, singletonWrapper);
        singletonWrapper.setSingletonFields(dependencyFields);
        singletonConsumers.addAll(dependencyFields);
        
        // Extract and set @Value fields
        var valueFields = extractValueFields(singleton.getClass(), singleton);
        singletonWrapper.setValueFields(valueFields);
        
        if (isProxyFactory(singleton.getClass())) {
            evaluateProxyFactory(singletonWrapper);
        }
        evaluateMethods(singletonWrapper);
    }

    private void evaluate(SingletonWrapper singleton) {
        if (singleton.getBean() != null) {
            throw new IllegalStateException("SingletonWrapper with bean already set");
        }
        singletonConsumers.add(singleton);
        var dependencyFields = dependencyFields(singleton);
        singleton.setSingletonFields(dependencyFields);
        singletonConsumers.addAll(dependencyFields);
        
        // Extract and set @Value fields
        var valueFields = extractValueFields(singleton.getBeanClass(), null);
        singleton.setValueFields(valueFields);
        
        if (isProxyFactory(singleton.getBeanClass())) {
            evaluateProxyFactory(singleton);
        }
        if (requiresConstructor(singleton)) {
            evaluateConstructor(singleton);
        }
        evaluateMethods(singleton);
    }

    private Collection<DependencyField> dependencyFields(SingletonWrapper singleton) {
        return FieldUtil.getFields(singleton.getBeanClass(), annotations::isDependencyField).stream()
                .map(field -> DependencyFields.createField(field, singleton)).collect(Collectors.toList());
    }
    
    private Collection<ValueField> extractValueFields(Class<?> beanClass, Object bean) {
        return FieldUtil.getFields(beanClass, field -> field.isAnnotationPresent(Value.class)).stream()
                .map(field -> {
                    Value annotation = field.getAnnotation(Value.class);
                    String propertyKey = ValueField.extractPropertyKey(annotation.value());
                    return new ValueField(field, propertyKey, annotation.mandatory());
                })
                .collect(Collectors.toList());
    }

    private Collection<DependencyField> unassignedDependencyFields(Object bean, SingletonWrapper wrapper) {
        return FieldUtil.getFields(bean.getClass(), annotations::isDependencyField).stream()
                .filter(field -> FieldUtil.getFieldValue(bean, field) == null)
                .map(field -> DependencyFields.createField(field, wrapper)).collect(Collectors.toList());
    }


    private void evaluateMethods(SingletonWrapper singleton) {
        MethodUtils.methods(singleton.getBeanClass(), this::isSingletonMethod).forEach(method -> {
            SingletonMethod singletonMethod;
            if (isInitMethod(method)) {
                var initMethod = new InitMethod(method, singleton, parameterFactory);
                singleton.addInitMethod(initMethod);
                singletonMethod = initMethod;
            } else {
                var beanMethod = new BeanCreationMethod(method, singleton, parameterFactory);
                if (isBeanMethod(method) && overrides.hasReplacements()) {
                    boolean fallback = singleton.getBeanClass().isAnnotationPresent(DefaultComponent.class);
                    if (overrides.replaces(beanMethod.getSingletonClass(), method, fallback)) return;
                    beanMethod.checkRuntimeOverrides(overrides, fallback);
                }
                singleton.addBeanMethod(beanMethod);
                singletonMethod = beanMethod;
            }
            if (!isEventListenerMethod(singletonMethod.getMethod())) {
                singletonConsumers.addAll(singletonMethod.getParameters());
            }
            if (singletonMethod.getReturnType() != Void.TYPE) {
                singletonMethod.addListener(this);
                singletonProducers.add(singletonMethod);
            }
            if (!singletonMethod.getReturnType().equals(Void.TYPE) && !singletonMethod.getReturnType().equals(Void.class)) {
                evaluate(new SingletonWrapper(singletonMethod.getSingletonClass(), aopProxyFactory));
            }
            if (isEventListenerMethod(method)) {
                validateEventMethod(method);
                eventDispatcher.addEventListenerMethod(new EventListenerMethod(singleton, method));
            }
        });
        evaluateScheduledMethods(singleton);
    }

    private void evaluateScheduledMethods(SingletonWrapper singleton) {
        MethodUtils.methods(singleton.getBeanClass(), this::isScheduledMethod).forEach(method -> {
            validateScheduledMethod(method);
            scheduler.register(singleton, method);
        });
    }

    private boolean isScheduledMethod(Method method) {
        return method.isAnnotationPresent(Scheduled.class);
    }

    private void validateScheduledMethod(Method method) {
        if (method.getParameterCount() != 0) {
            throw new IllegalStateException("Scheduled method must not have parameters: " + method);
        }
        if (!method.getReturnType().equals(Void.TYPE)) {
            throw new IllegalStateException("Scheduled method must return void: " + method);
        }
        if (Modifier.isStatic(method.getModifiers())) {
            throw new IllegalStateException("Scheduled method must not be static: " + method);
        }
        if (isSingletonMethod(method)) {
            throw new IllegalStateException("Scheduled method must not be combined with other MEAK method annotations: " + method);
        }
    }

    private boolean isEventListenerMethod(Method method) {
        return annotations.isEventListenerMethod(method);
    }

    private void validateEventMethod(Method method) {
        if (!"void".equals(method.getReturnType().getName()) && !method.getReturnType().equals(Void.TYPE)) {
            throw new IllegalStateException("Event listener method must return void: " + method);
        }
        if (method.getParameterCount() != 1) {
            throw new IllegalStateException("Event listener method must have exactly one parameter: " + method);
        }
    }

    private void evaluateConstructor(SingletonWrapper singleton) {
        var singletonConstructor = new SingletonConstructor(ClassUtils.getUniqueConstructor(singleton.getBeanClass()), parameterFactory,
                singleton.isAdditionalClass());
        singletonConstructor.addListener(this);
        singletonProducers.add(singletonConstructor);
        singletonConsumers.addAll(singletonConstructor.getParameters());
        if (isInitial(singletonConstructor)) {
            initialProducers.add(singletonConstructor);
        }
    }


    private void evaluateProxyFactory(SingletonWrapper singleton) {
        scanResult.getProxyInterfacesByFactory().getOrDefault(singleton.getBeanClass(), List.of()).forEach(interfaceClass -> {
            if (overrides.replaces(interfaceClass, interfaceClass, false)) return;
            var proxyCreator = new ProxyCreationMethodCall(singleton, interfaceClass);
            proxyCreator.addListener(this);
            singleton.addProxyCreationMethodCall(proxyCreator);
            singletonProducers.add(proxyCreator);
        });
    }

    private boolean requiresConstructor(SingletonWrapper singletonWrapper) {
        if (singletonWrapper.getBean() != null) {
            return false;
        }
        if (annotations.isAnnotatedComponent(singletonWrapper.getBeanClass())) {
            return true;
        }
        return singletonWrapper.isAdditionalClass();

    }

    private boolean isInitial(SingletonConstructor singletonConstructor) {
        return singletonConstructor.getParameters().isEmpty();
    }

    private boolean isProxyFactory(Class<?> c) {
        return ProxyFactory.class.isAssignableFrom(c);
    }

    private boolean isBeanMethod(Method method) {
        return annotations.isBeanMethod(method);
    }

    private boolean isSingletonMethod(Method method) {
        return annotations.isAnnotatedMethod(method);
    }

    private boolean isInitMethod(Method method) {
        return annotations.isInitializerMethod(method);
    }


    @Override
    public void onSingletonCreated(Object o) {
        if (log.isDebugEnabled()) {
            log.debug("Singleton created: {}", o);
        }
        singletons.add(o);
    }


}
