package dev.meak.deserialize;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.*;
import dev.meak.context.TestContextBuilder;
import dev.meak.utils.lang.CollectionUtils;
import dev.meak.validation.AllElementsMandatory;
import dev.meak.validation.Mandatory;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Parameter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DeserializationTest {

    private MainDeserializer mainDeserializer;
    private UserContext userContext;

    @BeforeAll
    void init() {
        var context = new TestContextBuilder()
                .withPackage("dev.meak.deserialize")
                .build();
        mainDeserializer = context.getSingleton(MainDeserializer.class);
        userContext = mock();
        when(userContext.getLocale()).thenReturn(Locale.GERMAN);
        when(userContext.getZoneId()).thenReturn(ZoneId.of("Europe/Berlin"));
    }

    static class Account {
        @dev.meak.ServerOnly @Mandatory String key = "stored";
        String name;
    }
    record Profile(Account account, @dev.meak.ServerOnly long quota) {}
    private Profile profile;

    @Test
    void serverOnlyCannotBeSubmittedAndIsNeverRequired() throws Exception {
        var field = getClass().getDeclaredField("profile");
        for (String json : List.of("{\"quota\":1}", "{\"account\":{\"key\":null}}")) {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize(json, field, userContext, results);
            assertThat(results.postProcessingResults(AccessDeniedError.class)).hasSize(1);
        }
        var results = new PostProcessingResults();
        var value = (Profile) mainDeserializer.deserialize("{\"account\":{\"name\":\"Ada\"}}", field, userContext, results);
        assertThat(results.getResults()).isEmpty();
        assertThat(value.account().key).isEqualTo("stored");
        assertThat(value.quota()).isZero();
    }

    record Batch(@Mandatory String label, int count, @ServerOnly boolean internal) {}

    @Test
    void cachedBindingsKeepValuesAndMandatoryStateLocalToEachInput() {
        for (int i = 0; i < 3; i++) {
            var results = new PostProcessingResults();
            var value = mainDeserializer.deserialize("{\"count\":2,\"label\":\"ok\"}", Batch.class, userContext, results);
            assertThat(value).isEqualTo(new Batch("ok", 2, false));
            assertThat(results.getResults()).isEmpty();
            var missing = mainDeserializer.deserialize("{}", Batch.class, userContext, results);
            assertThat(missing).isEqualTo(new Batch(null, 0, false));
            assertThat(results.postProcessingResults(InvalidValueError.class)).hasSize(2);
            var nulls = new PostProcessingResults();
            mainDeserializer.deserialize("{\"label\":null,\"count\":null}", Batch.class, userContext, nulls);
            assertThat(nulls.postProcessingResults(InvalidValueError.class)).hasSize(2);
        }
    }

    static class Names {
        @Mandatory String required;
        String optional;
    }

    @Test
    void mandatoryRejectsWhitespaceWithoutTrimmingValues() throws NoSuchFieldException {
        var required = Names.class.getDeclaredField("required");
        var optional = Names.class.getDeclaredField("optional");
        for (String input : List.of("   ", "\t\n", "\u2003")) {
            var results = new PostProcessingResults();
            var json = new com.google.gson.Gson().toJson(input);
            assertThat(mainDeserializer.deserialize(json, required, userContext, results)).isEqualTo(input);
            assertThat(results.postProcessingResults(InvalidValueError.class)).hasSize(1);
            var valid = new PostProcessingResults();
            assertThat(mainDeserializer.deserialize(json, optional, userContext, valid)).isEqualTo(input);
            assertThat(valid.postProcessingResults(InvalidValueError.class)).isEmpty();
        }
        var valid = new PostProcessingResults();
        assertThat(mainDeserializer.deserialize("\"  Ada  \"", required, userContext, valid)).isEqualTo("  Ada  ");
        assertThat(valid.postProcessingResults(InvalidValueError.class)).isEmpty();
    }

    @Test
    void deserializeIntField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"intField\":123}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getIntField()).isEqualTo(123);
    }

    @Test
    void preservesJsonNumberPrecisionAndIntegralExponentNotation() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = """
                {"bigDecimalField":1234.567890123456789, "intField":12e2}
                """;
        var bean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(bean.getBigDecimalField()).isEqualByComparingTo("1234.567890123456789");
        assertThat(bean.getIntField()).isEqualTo(1200);
    }

    @Test
    void deserializeCanonicalDecimalStringWithGermanLocale() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"doubleField\":\"1234.56\", \"bigDecimalField\":\"1234.56\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getDoubleField()).isEqualTo(1234.56);
        assertThat(testBean.getBigDecimalField()).isEqualByComparingTo("1234.56");
    }

    @Test
    void deserializeGermanDecimalString() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"doubleField\":\"1.234,56\", \"bigDecimalField\":\"1.234,56\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getDoubleField()).isEqualTo(1234.56);
        assertThat(testBean.getBigDecimalField()).isEqualByComparingTo("1234.56");
    }

    @Test
    void deserializeLocalizedIntegerString() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"integerObjectField\":\"1.234\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getIntegerObjectField()).isEqualTo(1234);
    }

    @Test
    void deserializeEnglishDecimalString() throws NoSuchMethodException {
        when(userContext.getLocale()).thenReturn(Locale.US);
        try {
            var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
            var json = "{\"doubleField\":\"1,234.56\", \"bigDecimalField\":\"1,234.56\"}";
            var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(testBean.getDoubleField()).isEqualTo(1234.56);
            assertThat(testBean.getBigDecimalField()).isEqualByComparingTo("1234.56");
        } finally {
            when(userContext.getLocale()).thenReturn(Locale.GERMAN);
        }
    }

    @Test
    void deserializeFractionalStringToIntegerFails() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var ppObjects = new PostProcessingResults();
        var json = "{\"integerObjectField\":\"1,5\"}";
        mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream()
                .map(InvalidValueError::getDeserializationContext)
                .map(DeserializationContext::getPath))
                .anyMatch("/testObject/integerObjectField"::equals);
    }

    @Test
    void deserializeStringField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"stringField\":\"test\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getStringField()).isEqualTo("test");
    }

    @Test
    void deserializeLocalDateField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"localDateField\":\"2021-01-01\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getLocalDateField()).isEqualTo(LocalDate.of(2021, 1, 1));
    }

    @Test
    void readsFurtherFieldsAfterEmptyArrays() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = """
                {"stringArrayField":[], "intArrayField":[], "localDateField":"2021-01-01"}
                """;
        var bean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(bean.getStringArrayField()).isEmpty();
        assertThat(bean.getIntArrayField()).isEmpty();
        assertThat(bean.getLocalDateField()).isEqualTo(LocalDate.of(2021, 1, 1));
    }

    @Test
    void deserializeArrayField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"stringArrayField\":[\"a\",\"b\"]}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getStringArrayField()).containsExactly("a", "b");
    }

    @Test
    void deserializeCollectionField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"stringCollectionField\":[\"a\",\"b\"]}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getStringCollectionField()).containsExactly("a", "b");
    }

    @Test
    void deserializeMapParameter() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodMap", Map.class).getParameters()[0];
        var json = "{\"a1\":\"R\",\"a8\":\"r\"}";
        var result = (Map<String, Character>) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(result).containsEntry("a1", 'R').containsEntry("a8", 'r');
    }

    @Test
    void deserializeMapField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"charMapField\":{\"a1\":\"R\",\"a8\":\"r\"}}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getCharMapField()).containsEntry("a1", 'R').containsEntry("a8", 'r');
    }

    @Test
    void deserializeNestedListOfMapsField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"charMapListField\":[{\"a1\":\"R\",\"a8\":\"r\"},{\"e4\":\"P\"}]}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getCharMapListField()).hasSize(2);
        assertThat(testBean.getCharMapListField().get(0)).containsEntry("a1", 'R').containsEntry("a8", 'r');
        assertThat(testBean.getCharMapListField().get(1)).containsEntry("e4", 'P');
    }

    @Test
    void deserializeIntParameter() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodInt", int.class).getParameters()[0];
        var json = "123";
        var result = mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(result).isEqualTo(123);
    }

    @Test
    @SuppressWarnings("unchecked")
    void deserializeCollectionParameter() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodCollection", Collection.class).getParameters()[0];
        var json = "[\"2021-01-01\",\"2021-01-02\"]";
        var result = (Collection<LocalDate>) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(result).containsExactly(LocalDate.of(2021, 1, 1), LocalDate.of(2021, 1, 2));
    }

    @Test
    void deserializeFormattedField() throws NoSuchMethodException {
        var json = "{\"localDate\":\"01.01.2021\"}";
        var parameter = getClass().getDeclaredMethod("testMethodLocalDateBean", BeanWithLocalDate.class).getParameters()[0];
        var beanWithLocalDate = (BeanWithLocalDate) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(beanWithLocalDate.getLocalDate()).isEqualTo(LocalDate.of(2021, 1, 1));
    }

    @Test
    void dateToLocalDateCollection() throws NoSuchMethodException {
        var date = getClass().getDeclaredMethod("testMethodLocalDateBean", BeanWithLocalDate.class).getParameters()[0];
        var json = "{\"localDate\": [\"01.01.2021\"]}";
        var result = (BeanWithLocalDate) mainDeserializer.deserialize(json, date, userContext, new PostProcessingResults());
        assertThat(result.getLocalDate()).isEqualTo(LocalDate.of(2021, 1, 1));
    }

    @Test
    void dateCollectionToLocalDate() throws NoSuchMethodException {
        var date = getClass().getDeclaredMethod("testMethodLocalDateCollectionBean", BeanWithLocalDateCollection.class).getParameters()[0];
        var json = "{\"localDates\": [\"01.01.2021\", \"02.01.2021\"]}";
        var result = (BeanWithLocalDateCollection) mainDeserializer.deserialize(json, date, userContext, new PostProcessingResults());
        assertThat(result.getLocalDates()).containsExactly(LocalDate.of(2021, 1, 1), LocalDate.of(2021, 1, 2));
    }

    @Test
    void integerParameterFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodInt", int.class).getParameters()[0];
        var ppObjects = new PostProcessingResults();
        mainDeserializer.deserialize("abc", parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/integer");
    }

    @Test
    void collectionParameterFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodCollection", Collection.class).getParameters()[0];
        var ppObjects = new PostProcessingResults();
        mainDeserializer.deserialize("[123]", parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(2);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).anyMatch(e -> e.getDeserializationContext().getPath().equals("/collection[0]"));
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).anyMatch(e -> e.getDeserializationContext().getPath().equals("/collection"));
    }


    @Test
    void nestedFieldFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter2", TestBean2.class).getParameters()[0];
        var json = "{\"intField\":123,\"testBeanField\":{\"intField\":\"abc\"}}";
        var ppObjects = new PostProcessingResults();
        mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/test/testBeanField/intField"::equals);
    }

    @Test
    void arrayElementFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"intArrayField\":[0,1,\"a\",3]}";
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/intArrayField[2]"::equals);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/intArrayField"::equals);
        assertThat(testBean.getIntArrayField()).containsExactly(0, 1, 0, 3);
    }

    @Test
    void collectionElementFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"intCollectionField\":[\"a\",\"b\",3]}";
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/intCollectionField[0]"::equals);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/intCollectionField[1]"::equals);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/intCollectionField"::equals);
        assertThat(testBean.getIntCollectionField()).containsExactly(null, null, 3);
    }

    @Test
    void formattedFieldFailed() throws NoSuchMethodException {
        var json = "{\"localDate\":\"01. Januar 2021\"}";
        var ppObjects = new PostProcessingResults();
        var parameter = getClass().getDeclaredMethod("testMethodLocalDateBean", BeanWithLocalDate.class).getParameters()[0];
        mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/localDateBean/localDate");
    }

    @Test
    @DisplayName("Missing mandatory field-value in nested object fieldl")
    void missingMandatoryField1() throws NoSuchMethodException {
        var json = """
                {
                    "stringField": "123",
                    "objectField": {
                        "localDateField": null
                
                    }
                }""";
        var ppObjects = new PostProcessingResults();
        var parameter = getClass().getDeclaredMethod("testMethodMandatory", BeanWithMandatoryFields.class).getParameters()[0];
        var bean = (BeanWithMandatoryFields) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(bean.getObjectField()).isNotNull();
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/model/objectField/localDateField");
    }

    @Test
    @DisplayName("Missing mandatory object field value in nested object fieldl")
    void missingMandatoryField2() throws NoSuchMethodException {
        var json = """
                {
                    "stringField": "123",
                    "objectField": {
                        "localDateField": null
                
                    }
                }""";
        var ppObjects = new PostProcessingResults();
        var parameter = getClass().getDeclaredMethod("testMethodMandatory", BeanWithMandatoryFields.class).getParameters()[0];
        var bean = (BeanWithMandatoryFields) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(bean.getObjectField()).isNotNull();
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/model/objectField/localDateField");
    }


    @Test
    void deserializeRecord() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestRecord.class).getParameters()[0];
        var json = "{\"intField\":123,\"stringField\":\"test\",\"localDateField\":\"2021-01-01\"}";
        var testRecord = (TestRecord) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testRecord.intField()).isEqualTo(123);
        assertThat(testRecord.stringField()).isEqualTo("test");
        assertThat(testRecord.localDateField()).isEqualTo(LocalDate.of(2021, 1, 1));
    }

    @Test
    void deserializeBooleanField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"booleanField\":true}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.isBooleanField()).isTrue();
    }

    @Test
    void deserializeBooleanFieldFromString() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"booleanField\":\"true\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.isBooleanField()).isTrue();
    }

    @Test
    void deserializeBooleanFieldFailed() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"booleanField\":\"abc\"}";
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class).stream().map(InvalidValueError::getDeserializationContext).map(DeserializationContext::getPath)).anyMatch("/testObject/booleanField"::equals);
        assertThat(testBean.isBooleanField()).isFalse();
    }

    @Test
    void deserializeCharField() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"charField\":\"a\"}";
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
        assertThat(testBean.getCharField()).isEqualTo('a');
    }

    @Test
    void deserializeCharFieldFailed_TooLong() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"charField\":\"abc\", \"intField\":123}";
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/testObject/charField");
        assertThat(testBean.getCharField()).isEqualTo('\u0000');
    }

    @Test
    void deserializeCharFieldFailed_WrongType() throws NoSuchMethodException {
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var json = "{\"charField\":123, \"intField\":123}";
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(ppObjects.postProcessingResults(InvalidValueError.class)).hasSize(1);
        var error = CollectionUtils.first(ppObjects.postProcessingResults(InvalidValueError.class));
        assertThat(error.getDeserializationContext().getPath()).isEqualTo("/testObject/charField");
        assertThat(testBean.getCharField()).isEqualTo('\u0000');
    }

    @Test
    void emptyObject() throws NoSuchMethodException {
        var json = "{}";
        var parameter = getClass().getDeclaredMethod("testMethodBeanParameter", TestBean.class).getParameters()[0];
        var ppObjects = new PostProcessingResults();
        var testBean = (TestBean) mainDeserializer.deserialize(json, parameter, userContext, ppObjects);
        assertThat(testBean).isNotNull();
        assertThat(testBean.getIntField()).isEqualTo(0);
        assertThat(testBean.getStringField()).isNull();
        assertThat(testBean.getLocalDateField()).isNull();
        assertThat(testBean.isBooleanField()).isFalse();
        assertThat(testBean.getCharField()).isEqualTo('\u0000');
    }

    @Nested
    class OwnershipTest {

        @Test
        void guardOnClassAcceptsObject() throws NoSuchMethodException {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize("{\"customerId\":\"customer-1\",\"name\":\"Customer\"}",
                    parameter(GuardedCustomerForm.class), ownerUserContext("mara"), results);

            assertThat(results.postProcessingResults(AccessDeniedError.class)).isEmpty();
        }

        @Test
        void guardOnParameterAcceptsObject() throws NoSuchMethodException {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize("{\"customerId\":\"customer-1\",\"name\":\"Customer\"}",
                    parameter(PlainCustomerForm.class), ownerUserContext("mara"), results);

            assertThat(results.postProcessingResults(AccessDeniedError.class)).isEmpty();
        }

        @Test
        void guardRejectionRequiresAuthorization() throws NoSuchMethodException {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize("{\"customerId\":\"customer-1\",\"name\":\"Customer\"}",
                    parameter(GuardedCustomerForm.class), ownerUserContext("juju"), results);

            assertThat(results.postProcessingResults(AccessDeniedError.class))
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.authenticate()).isTrue();
                        assertThat(error.reject()).isFalse();
                        assertThat(error.isAuthenticationRequired()).isFalse();
                        assertThat(error.getDeserializationContext().getAnnotationClass()).isEqualTo(OwnedBy.class);
                    });
        }

        @Test
        void unauthenticatedUserCannotSubmitGuardedObject() throws NoSuchMethodException {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize("{\"customerId\":\"customer-1\",\"name\":\"Customer\"}",
                    parameter(GuardedCustomerForm.class), unauthenticatedUserContext(), results);

            assertThat(results.postProcessingResults(AccessDeniedError.class))
                    .singleElement()
                    .extracting(AccessDeniedError::isAuthenticationRequired)
                    .isEqualTo(true);
        }

        @Test
        void nestedGuardedObjectsAreCheckedIndividually() throws NoSuchMethodException {
            var results = new PostProcessingResults();
            mainDeserializer.deserialize("""
                            {
                              "customerId": "customer-1",
                              "name": "outer",
                              "detail": {
                                "customerId": "customer-2",
                                "name": "nested"
                              }
                            }
                            """,
                    parameter(NestedGuardedCustomerForm.class), ownerUserContext("mara"), results);

            assertThat(results.postProcessingResults(AccessDeniedError.class))
                    .singleElement()
                    .extracting(error -> error.getDeserializationContext().getPath())
                    .isEqualTo("/model/detail");
        }

        private Parameter parameter(Class<?> modelClass) throws NoSuchMethodException {
            return getClass().getDeclaredMethod("ownedForm", modelClass).getParameters()[0];
        }

        @SuppressWarnings("unused")
        void ownedForm(@FormData("model") GuardedCustomerForm form) {
        }

        @SuppressWarnings("unused")
        void ownedForm(@OwnedBy(CustomerOwnershipGuard.class) @FormData("model") PlainCustomerForm form) {
        }

        @SuppressWarnings("unused")
        void ownedForm(@FormData("model") NestedGuardedCustomerForm form) {
        }
    }


    @Nested
    class PostProcessorTest {
        private MainDeserializer mainDeserializer;
        private ArgumentCaptor<DeserializationContext> deserializationContextArgumentCaptor;
        private ArgumentCaptor<Object> valueCaptor;
        private ArgumentCaptor<PostProcessingResults> postPricessingObjectCaptor;
        private TestPostProcessor postProcessorMock;
        private final PostProcessingResults postProcessingResults = new PostProcessingResults();
        private Parameter parameter;

        @BeforeEach
        void initArgumentCaptors() {
            deserializationContextArgumentCaptor = ArgumentCaptor.forClass(DeserializationContext.class);
            valueCaptor = ArgumentCaptor.forClass(Object.class);
            postPricessingObjectCaptor = ArgumentCaptor.forClass(PostProcessingResults.class);
        }


        @BeforeEach
        void initContext() {
            postProcessorMock = mock(TestPostProcessor.class);
            var context = new TestContextBuilder()
                    .withSingletonClass(ArrayDeserializer.class)
                    .withSingletonClass(CollectionDeserializer.class)
                    .withSingletonClass(EnumDeserializer.class)
                    .withSingletonClass(FormattedDeserializer.class)
                    .withSingletonClass(LocalDateDeserializer.class)
                    .withSingletonClass(MainDeserializer.class)
                    .withSingletonClass(NumberDeserializer.class)
                    .withSingletonClass(ObjectDeserializer.class)
                    .withSingletonClass(StringDeserializer.class)
                    .withSingletonClass(PostProcessing.class)
                    .withSingleton(postProcessorMock).build();
            mainDeserializer = context.getSingleton(MainDeserializer.class);
        }

        @BeforeEach
        void initParameter() throws NoSuchMethodException {
            parameter = DeserializationTest.class.getDeclaredMethod("testMethodPostProcessing", PostProcessorTestBean1.class).getParameters()[0];
        }

        @Test
        void deserialize() throws NoSuchFieldException {
            var json = """
                    {
                        "beanField": {
                            "localDate": "2021-01-01"
                        }
                    }""";

            var result = ((PostProcessorTestBean1) mainDeserializer.deserialize(json, parameter, userContext, postProcessingResults));

            assertThat(result).isNotNull();
            assertThat(postProcessingResults.postProcessingResults(InvalidValueError.class)).isEmpty();
            assertThat(result.getBeanField()).isNotNull();
            assertThat(result.getBeanField().getLocalDate()).isEqualTo(LocalDate.of(2021, 1, 1));

            verify(postProcessorMock, times(3)).postProcess(deserializationContextArgumentCaptor.capture(), valueCaptor.capture(), postPricessingObjectCaptor.capture());

            var paths = deserializationContextArgumentCaptor.getAllValues().stream().map(DeserializationContext::getPath).toList();
            assertThat(paths).containsExactlyInAnyOrder(
                    "/model/beanField/localDate",
                    "/model/beanField",
                    "/model"
            );

            assertThat(valueCaptor.getAllValues()).containsExactlyInAnyOrder(
                    LocalDate.of(2021, 1, 1),
                    new PostProcessorTestBean2(LocalDate.of(2021, 1, 1)),
                    new PostProcessorTestBean1(new PostProcessorTestBean2(LocalDate.of(2021, 1, 1)))
            );

            var targets = deserializationContextArgumentCaptor.getAllValues().stream().map(DeserializationContext::getTarget).toList();
            assertThat(targets).containsExactlyInAnyOrder(
                    PostProcessorTestBean2.class.getDeclaredField("localDate"),
                    PostProcessorTestBean1.class.getDeclaredField("beanField"),
                    parameter
            );

            var annotationClasses = deserializationContextArgumentCaptor.getAllValues().stream()
                    .map(DeserializationContext::getAnnotationClass)
                    .map(Class.class::cast)
                    .toList();
            assertThat(annotationClasses).containsExactlyInAnyOrder(
                    PostProcessorTestAnnotation.class,
                    PostProcessorTestAnnotation.class,
                    PostProcessorTestAnnotation.class);

            var userContexts = deserializationContextArgumentCaptor.getAllValues().stream().map(DeserializationContext::getUserContext).toList();
            assertThat(userContexts).containsExactlyInAnyOrder(
                    userContext,
                    userContext,
                    userContext
            );

        }

    }


    @SuppressWarnings("unused")
    void testMethodBeanParameter(@FormData("testObject") TestBean testBean) {

    }

    void testMethodBeanParameter(@FormData("testObject") TestRecord testRecord) {

    }

    @SuppressWarnings("unused")
    void testMethodBeanParameter2(@FormData("test") TestBean2 testBean) {

    }


    @SuppressWarnings("unused")
    void testMethodInt(@QueryParameter("integer") int i) {

    }

    @SuppressWarnings("unused")
    void testMethodCollection(@FormData("collection") @AllElementsMandatory Collection<LocalDate> collection) {

    }

    @SuppressWarnings("unused")
    void testMethodMap(@FormData("map") Map<String, Character> map) {

    }


    @SuppressWarnings("unused")
    void testMethodLocalDateBean(@FormData("localDateBean") BeanWithLocalDate bean) {

    }

    @SuppressWarnings("unused")
    void testMethodLocalDateCollectionBean(@FormData("localDateBean") BeanWithLocalDateCollection bean) {

    }

    @SuppressWarnings("unused")
    void testMethodMandatory(@FormData("model") BeanWithMandatoryFields bean) {

    }

    @SuppressWarnings("unused")
    void testMethodPostProcessing(@FormData("model") @PostProcessorTestAnnotation PostProcessorTestBean1 bean) {

    }

    private UserContext ownerUserContext(String userId) {
        var context = mock(UserContext.class);
        when(context.isAuthenticated()).thenReturn(true);
        when(context.getUserId()).thenReturn(userId);
        when(context.getLocale()).thenReturn(Locale.GERMAN);
        when(context.getZoneId()).thenReturn(ZoneId.of("Europe/Berlin"));
        return context;
    }

    private UserContext unauthenticatedUserContext() {
        var context = mock(UserContext.class);
        when(context.isAuthenticated()).thenReturn(false);
        when(context.getLocale()).thenReturn(Locale.GERMAN);
        when(context.getZoneId()).thenReturn(ZoneId.of("Europe/Berlin"));
        return context;
    }

    @OwnedBy(CustomerOwnershipGuard.class)
    @Data
    static class GuardedCustomerForm implements CustomerFormContract {
        private String customerId;
        private String name;
    }

    @Data
    static class PlainCustomerForm implements CustomerFormContract {
        private String customerId;
        private String name;
    }

    @Data
    static class NestedGuardedCustomerForm implements CustomerFormContract {
        private String customerId;
        private String name;
        private GuardedCustomerForm detail;
    }

    interface CustomerFormContract {
        String getCustomerId();
    }

    public static class CustomerOwnershipGuard implements OwnershipGuard<CustomerFormContract> {
        @Override
        public boolean mayAccess(CustomerFormContract value, UserContext userContext) {
            return "mara".equals(userContext.getUserId()) && "customer-1".equals(value.getCustomerId());
        }
    }


    @Data
    static class TestBean {
        private int intField;
        private Integer integerObjectField;
        private Double doubleField;
        private BigDecimal bigDecimalField;
        private String stringField;
        private LocalDate localDateField;
        private boolean booleanField;
        private char charField;

        @AllElementsMandatory
        private String[] stringArrayField;

        @AllElementsMandatory
        private int[] intArrayField;

        @AllElementsMandatory
        private Collection<String> stringCollectionField;

        @AllElementsMandatory
        private Collection<Integer> intCollectionField;

        private Map<String, Character> charMapField;

        private List<Map<String, Character>> charMapListField;
    }

    @Data
    static class TestBean2 {
        private int intField;
        private TestBean testBeanField;
    }

    record TestRecord(int intField, String stringField, LocalDate localDateField) {
        // This is just a record to test deserialization of records
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class BeanWithLocalDate {

        @UseFormatter(LocalDateFormatter.class)
        private LocalDate localDate;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class BeanWithLocalDateCollection {

        @AllElementsMandatory
        @UseFormatter(LocalDateFormatter.class)
        private Collection<LocalDate> localDates;
    }


    @Data
    static class BeanWithMandatoryFields {

        @Mandatory
        private String stringField;

        @Mandatory
        private BeanWithMandatoryField objectField;
    }

    @Data
    static class BeanWithMandatoryField {

        @Mandatory
        private LocalDate localDateField;
    }

    static class LocalDateFormatter implements Formatter<LocalDate> {

        @Override
        public String format(LocalDate localDate, Locale locale, ZoneId zoneId) {
            DateTimeFormatter formatter = DateTimeFormatter
                    .ofLocalizedDate(FormatStyle.MEDIUM) // oder SHORT, LONG
                    .withLocale(locale)
                    .withZone(zoneId);
            return formatter.format(localDate);
        }

        @Override
        public LocalDate parse(String s, Locale locale, ZoneId zoneId) {
            DateTimeFormatter formatter = DateTimeFormatter
                    .ofLocalizedDate(FormatStyle.MEDIUM) // oder SHORT, LONG
                    .withLocale(locale)
                    .withZone(zoneId);
            try {
                return LocalDate.parse(s, formatter);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Invalid date format", e);
            }

        }
    }


    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.PARAMETER})
    @PostProcessor(TestPostProcessor.class)
    @interface PostProcessorTestAnnotation {

    }

    interface TestPostProcessor extends DeserializationPostProcessor {

    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class PostProcessorTestBean1 {

        @PostProcessorTestAnnotation
        private PostProcessorTestBean2 beanField;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class PostProcessorTestBean2 {

        @PostProcessorTestAnnotation
        LocalDate localDate;
    }


    @Nested
    class CollectionFieldTest {

        @Data
        static class ListModel {
            private List<Integer> intList;
        }

        @Test
        void deserializeIntegerList_empty() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"intList\":[]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getIntList()).isEmpty();
        }

        @Test
        void deserializeIntegerList_oneElement() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"intList\":[42]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getIntList()).containsExactly(42);
        }

        @Test
        void deserializeIntegerList_twoElements() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"intList\":[1,2]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getIntList()).containsExactly(1, 2);
        }

        @Test
        void deserializeIntegerList_fieldNotPresent() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getIntList()).isNotNull();
        }

        @SuppressWarnings("unused")
        void testMethodListModel(@FormData("model") ListModel model) {
        }
    }


    @Nested
    class ArrayFieldTest {

        @Data
        static class ListModel {
            private ItemModel[] items;
        }

        @Data
        static class ItemModel {
            private Integer item;
        }

        @Test
        void deserializeIntegerList_empty() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"items\":[]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getItems()).isEmpty();
        }

        @Test
        void deserializeIntegerList_oneElement() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"items\":[{\"item\":42}]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getItems()).singleElement().extracting(ItemModel::getItem).isEqualTo(42);
        }

        @Test
        void deserializeIntegerList_twoElements() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{\"items\":[{\"item\":1},{\"item\":2}]}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getItems())
                    .hasSize(2)
                    .extracting(ItemModel::getItem)
                    .containsExactly(1, 2);
        }

        @Test
        void deserializeIntegerList_fieldNotPresent() throws NoSuchMethodException {
            var parameter = getClass().getDeclaredMethod("testMethodListModel", ListModel.class).getParameters()[0];
            var json = "{}";
            var model = (ListModel) mainDeserializer.deserialize(json, parameter, userContext, new PostProcessingResults());
            assertThat(model.getItems()).isNotNull();
        }

        @SuppressWarnings("unused")
        void testMethodListModel(@FormData("model") ListModel model) {
        }
    }
}
