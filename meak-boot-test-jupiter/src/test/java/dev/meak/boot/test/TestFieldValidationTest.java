package dev.meak.boot.test;

import dev.meak.context.Inject;
import dev.meak.test.Captor;
import dev.meak.test.Mock;
import dev.meak.test.Spy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.TestInstanceFactoryContext;
import org.junit.jupiter.api.extension.TestInstantiationException;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

class TestFieldValidationTest {
    @MeakTest
    static class ConflictingDouble {
        @Mock @Spy Runnable task;
    }

    @MeakTest
    static class InjectedCaptor {
        @Inject @Captor ArgumentCaptor<String> text;
    }

    @MeakTest
    static class WrongField {
        @Captor List<String> values;
    }

    @MeakTest
    static class NestedType {
        @Captor ArgumentCaptor<List<String>> values;
    }

    @Test
    void rejectsCompetingFieldAnnotations() {
        assertInvalid(ConflictingDouble.class, "task", "only use one");
        assertInvalid(InjectedCaptor.class, "text", "only use one");
    }

    @Test
    void captorMustHaveTheRightContainerAndAConcreteArgument() {
        assertInvalid(WrongField.class, "values", "ArgumentCaptor<T>");
        assertInvalid(NestedType.class, "values", "concrete class");
    }

    private void assertInvalid(Class<?> type, String field, String reason) {
        var factory = mock(TestInstanceFactoryContext.class);
        doReturn(type).when(factory).getTestClass();
        var error = assertThrows(TestInstantiationException.class,
                () -> new MeakTestExtension().createTestInstance(factory, null));
        assertTrue(error.getMessage().contains(field), error::getMessage);
        assertTrue(error.getMessage().contains(reason), error::getMessage);
    }
}
