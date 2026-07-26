package li.selman.jackson.jspecify.spi;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Field;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class JSpecifyNullabilityInspectorTest {

    private final JSpecifyNullabilityInspector inspector = new JSpecifyNullabilityInspector();

    // These fields are only ever read via reflection (getDeclaredField) to inspect their declared
    // AnnotatedType, never actually assigned - no initializer needed for that purpose.
    @SuppressWarnings("NullAway.Init")
    static class Fields {
        String required;

        @Nullable String nullable;

        List<String> requiredListOfRequired;
        List<@Nullable String> requiredListOfNullable;

        @Nullable List<String> nullableListOfRequired;
    }

    @Test
    void nonAnnotatedTypeIsNotNullable() throws NoSuchFieldException {
        assertThat(inspector.isNullable(annotatedTypeOf("required"))).isFalse();
    }

    @Test
    void nullableAnnotatedFieldIsNullable() throws NoSuchFieldException {
        assertThat(inspector.isNullable(annotatedTypeOf("nullable"))).isTrue();
    }

    @Test
    void rootTypeArgumentNullabilityIsIndependentOfElementNullability() throws NoSuchFieldException {
        AnnotatedType required = annotatedTypeOf("requiredListOfNullable");
        assertThat(inspector.isNullable(required)).isFalse();

        AnnotatedType elementType = ((AnnotatedParameterizedType) required).getAnnotatedActualTypeArguments()[0];
        assertThat(inspector.isNullable(elementType)).isTrue();
    }

    @Test
    void listElementIsNotNullableByDefault() throws NoSuchFieldException {
        AnnotatedType listType = annotatedTypeOf("requiredListOfRequired");
        AnnotatedType elementType = ((AnnotatedParameterizedType) listType).getAnnotatedActualTypeArguments()[0];
        assertThat(inspector.isNullable(elementType)).isFalse();
    }

    @Test
    void nullableListOfRequiredElementsHasNullableRootButRequiredElement() throws NoSuchFieldException {
        AnnotatedType listType = annotatedTypeOf("nullableListOfRequired");
        assertThat(inspector.isNullable(listType)).isTrue();

        AnnotatedType elementType = ((AnnotatedParameterizedType) listType).getAnnotatedActualTypeArguments()[0];
        assertThat(inspector.isNullable(elementType)).isFalse();
    }

    @Test
    void sharedInstanceIsStateless() {
        assertThat(JSpecifyNullabilityInspector.INSTANCE).isNotNull();
    }

    private static AnnotatedType annotatedTypeOf(String fieldName) throws NoSuchFieldException {
        Field field = Fields.class.getDeclaredField(fieldName);
        return field.getAnnotatedType();
    }
}
