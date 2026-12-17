package dev.meak.context;

import org.mockito.Mockito;

import java.util.Arrays;

public class TestContextBuilder extends AppContextBuilderImpl implements AppContextBuilder {


    public TestContextBuilder withMock(Object singleton) {
        if (singleton instanceof Class) {
            withSingleton(Mockito.mock((Class<?>) singleton));
        } else {
            withSingleton(singleton);
        }
        return this;
    }

    public TestContextBuilder withMocks(Object... mocks) {
        Arrays.stream(mocks).forEach(this::withMock);
        return this;
    }

    public TestContextBuilder withMeakApi() {
        withPackage("dev.meak");
        return this;
    }



    /*
    private Set<Class<? extends Annotation>> getAllMeakAnnotations() {
        return new Reflections("dev.meak", new TypeAnnotationsScanner(), new SubTypesScanner()).getTypesAnnotatedWith(Target.class).stream()
                .filter(Class::isAnnotation)
                .map(c -> (Class<? extends Annotation>) c).collect(Collectors.toSet());
    }
    */

}
