package dev.meak.context;

import org.mockito.Mockito;

import java.util.Arrays;

public class TestContextBuilder extends AppContextBuilderImpl {

    public TestContextBuilder() {
        withStrictFields();
    }

    public TestContextBuilder withMock(Object singleton) {
        var instance = singleton instanceof Class<?> type ? Mockito.mock(type) : singleton;
        withOverride(mockType(instance), instance);
        return this;
    }

    static Class<?> mockType(Object instance) {
        var details = Mockito.mockingDetails(instance);
        return details.isMock() ? details.getMockCreationSettings().getTypeToMock() : instance.getClass();
    }

    public TestContextBuilder withMocks(Object... mocks) {
        Arrays.stream(mocks).forEach(this::withMock);
        return this;
    }

    public TestContextBuilder withMeakApi() {
        withPackage("dev.meak");
        return this;
    }
}
