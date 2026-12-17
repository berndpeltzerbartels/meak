package dev.meak.boot.test;

import dev.meak.context.AppContext;
import dev.meak.context.IntegrationTestContext;
import dev.meak.context.TestClient;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.jupiter.api.extension.TestInstanceFactory;
import org.junit.jupiter.api.extension.TestInstanceFactoryContext;
import org.junit.jupiter.api.extension.TestInstantiationException;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeakBootTestExtension implements TestInstanceFactory, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(MeakBootTestExtension.class);

    @Override
    public Object createTestInstance(TestInstanceFactoryContext factoryContext, ExtensionContext extensionContext) throws TestInstantiationException {
        var testClass = factoryContext.getTestClass();
        var testFields = createTestFields(testClass);
        var context = createContext(testClass, testFields.singletons());
        addInTestContextFields(testFields.fields(), testFields.inTestContextFields(), context);
        addFrameworkFields(testClass, testFields.fields(), context);
        extensionContext.getRoot().getStore(NAMESPACE).put(testClass, context);
        var testInstance = context.getSingleton(testClass);
        injectTestFields(testInstance, testFields.fields());
        return testInstance;
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        var parameterType = parameterContext.getParameter().getType();
        return parameterType.equals(IntegrationTestContext.class)
                || parameterType.equals(AppContext.class)
                || parameterType.equals(TestClient.class);
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) throws ParameterResolutionException {
        var context = getContext(extensionContext);
        var parameterType = parameterContext.getParameter().getType();
        if (parameterType.equals(IntegrationTestContext.class)) {
            return context;
        }
        if (parameterType.equals(AppContext.class)) {
            return context.getAppContext();
        }
        if (parameterType.equals(TestClient.class)) {
            return context.openPage("/");
        }
        throw new ParameterResolutionException("Unsupported parameter type: " + parameterType.getName());
    }

    private IntegrationTestContext createContext(Class<?> testClass, Collection<Object> singletons) {
        var annotation = testClass.getAnnotation(MeakBootTest.class);
        if (annotation == null) {
            throw new TestInstantiationException("Missing @MeakBootTest on " + testClass.getName());
        }
        var builder = IntegrationTestContext.builder()
                .withBasePackageClass(testClass)
                .withSingleton(testClass);
        for (String packageName : annotation.packages()) {
            builder.withPackage(packageName);
        }
        for (Class<?> packageClass : annotation.packageClasses()) {
            builder.withBasePackageClass(packageClass);
        }
        singletons.forEach(builder::withSingleton);
        return builder.build();
    }

    private TestFields createTestFields(Class<?> testClass) {
        var fields = new HashMap<Field, Object>();
        var singletons = new ArrayList<Object>();
        var inTestContextFields = new ArrayList<Field>();
        for (Field field : fields(testClass)) {
            var mock = isMockField(field);
            var spy = isSpyField(field);
            var inTestContext = isInTestContextField(field);
            var instanceProducerAnnotations = List.of(mock, spy, inTestContext).stream().filter(Boolean::booleanValue).count();
            if (instanceProducerAnnotations > 1) {
                throw new TestInstantiationException("Field may only use one of @Mock, @Spy, or @InTestContext: " + field);
            }
            if (mock) {
                var instance = Mockito.mock(field.getType());
                fields.put(field, instance);
                singletons.add(instance);
            }
            if (spy) {
                var instance = Mockito.mock(field.getType(), Mockito.withSettings()
                        .useConstructor()
                        .defaultAnswer(Mockito.CALLS_REAL_METHODS));
                fields.put(field, instance);
                singletons.add(instance);
            }
            if (inTestContext) {
                singletons.add(field.getType());
                inTestContextFields.add(field);
            }
            if (isCaptorField(field)) {
                fields.put(field, ArgumentCaptor.forClass(captorType(field)));
            }
        }
        return new TestFields(fields, singletons, inTestContextFields);
    }

    private void addFrameworkFields(Class<?> testClass, Map<Field, Object> fields, IntegrationTestContext context) {
        for (Field field : fields(testClass)) {
            if (field.getType().equals(IntegrationTestContext.class)) {
                fields.putIfAbsent(field, context);
            }
        }
    }

    private void addInTestContextFields(Map<Field, Object> fields, Collection<Field> inTestContextFields, IntegrationTestContext context) {
        for (Field field : inTestContextFields) {
            fields.put(field, context.getSingleton(field.getType()));
        }
    }

    private boolean isMockField(Field field) {
        return hasAnnotation(field, dev.meak.test.Mock.class, "org.mockito.Mock");
    }

    private boolean isSpyField(Field field) {
        return hasAnnotation(field, dev.meak.test.Spy.class, "org.mockito.Spy");
    }

    private boolean isCaptorField(Field field) {
        return hasAnnotation(field, dev.meak.test.Captor.class, "org.mockito.Captor");
    }

    private boolean isInTestContextField(Field field) {
        return field.isAnnotationPresent(dev.meak.test.InTestContext.class);
    }

    private boolean hasAnnotation(Field field, Class<? extends Annotation> meakAnnotation, String optionalAnnotationName) {
        return field.isAnnotationPresent(meakAnnotation)
                || List.of(field.getAnnotations()).stream()
                .anyMatch(annotation -> annotation.annotationType().getName().equals(optionalAnnotationName));
    }

    private Class<?> captorType(Field field) {
        Type type = field.getGenericType();
        if (!(type instanceof ParameterizedType parameterizedType)) {
            throw new TestInstantiationException("@Captor field must use ArgumentCaptor<T>: " + field);
        }
        Type capturedType = parameterizedType.getActualTypeArguments()[0];
        if (!(capturedType instanceof Class<?> clazz)) {
            throw new TestInstantiationException("@Captor field type must be a concrete class: " + field);
        }
        return clazz;
    }

    private void injectTestFields(Object testInstance, Map<Field, Object> fields) {
        for (Map.Entry<Field, Object> entry : fields.entrySet()) {
            try {
                entry.getKey().setAccessible(true);
                entry.getKey().set(testInstance, entry.getValue());
            } catch (IllegalAccessException e) {
                throw new TestInstantiationException("Could not inject test field " + entry.getKey(), e);
            }
        }
    }

    private IntegrationTestContext getContext(ExtensionContext extensionContext) {
        return extensionContext.getRoot().getStore(NAMESPACE)
                .get(extensionContext.getRequiredTestClass(), IntegrationTestContext.class);
    }

    private Collection<Field> fields(Class<?> type) {
        var fields = new ArrayList<Field>();
        var current = type;
        while (current != null && !current.equals(Object.class)) {
            fields.addAll(java.util.List.of(current.getDeclaredFields()));
            current = current.getSuperclass();
        }
        return fields;
    }

    private record TestFields(Map<Field, Object> fields, Collection<Object> singletons,
                              Collection<Field> inTestContextFields) {
    }
}
