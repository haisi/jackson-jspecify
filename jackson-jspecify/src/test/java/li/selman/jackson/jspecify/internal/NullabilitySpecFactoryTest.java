package li.selman.jackson.jspecify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import li.selman.jackson.jspecify.internal.NullabilitySpec.Shape;
import li.selman.jackson.jspecify.spi.JSpecifyNullabilityInspector;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class NullabilitySpecFactoryTest {

    private final NullabilitySpecFactory factory = new NullabilitySpecFactory(JSpecifyNullabilityInspector.INSTANCE);

    // These fields are only ever read via reflection (getDeclaredField) to inspect their declared
    // AnnotatedType, never actually assigned - no initializer needed for that purpose.
    @SuppressWarnings("NullAway.Init")
    static class Fields {
        List<String> listOfRequired;
        List<@Nullable String> listOfNullable;

        @Nullable List<String> nullableListOfRequired;

        Set<String> setOfRequired;

        Map<String, Integer> mapOfRequiredToRequired;
        Map<@Nullable String, Integer> mapOfNullableKeyToRequired;
        Map<String, @Nullable Integer> mapOfRequiredKeyToNullable;

        String[] arrayOfRequired;
        // Java's array annotation syntax is easy to get backwards: a TYPE_USE annotation written
        // before the element type (`@Nullable String[]`) attaches to the *component*, not the
        // array. `String @Nullable [] x` is the syntax that annotates the array itself.
        @Nullable String[] arrayOfNullableElements;

        String @Nullable [] nullableArrayOfRequiredElements;

        Optional<String> optionalOfRequired;
        Optional<@Nullable String> optionalOfNullable;

        Map<String, List<Set<String>>> deeplyNested;

        String plainScalar;

        // A parameterized type that is none of List/Set/Collection, Map, or Optional - an
        // arbitrary generic wrapper. Should fall back to SCALAR: its own contents (if it turns out
        // to be a bean) validate independently when Jackson constructs it, same as any other
        // nested bean type.
        Box<String> customGeneric;
    }

    @SuppressWarnings("NullAway.Init")
    static class Box<T> {
        T value;
    }

    private NullabilitySpec specOf(String fieldName) throws NoSuchFieldException {
        Field field = Fields.class.getDeclaredField(fieldName);
        return factory.create(field.getAnnotatedType());
    }

    @Test
    void plainScalarHasNoTypeArguments() throws Exception {
        NullabilitySpec spec = specOf("plainScalar");
        assertThat(spec.nullable()).isFalse();
        assertThat(spec.shape()).isEqualTo(Shape.SCALAR);
        assertThat(spec.typeArguments()).isEmpty();
    }

    @Test
    void listOfRequiredElements() throws Exception {
        NullabilitySpec spec = specOf("listOfRequired");
        assertThat(spec.nullable()).isFalse();
        assertThat(spec.shape()).isEqualTo(Shape.COLLECTION);
        assertThat(spec.typeArguments()).hasSize(1);
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
    }

    @Test
    void listOfNullableElements() throws Exception {
        NullabilitySpec spec = specOf("listOfNullable");
        assertThat(spec.nullable()).isFalse();
        assertThat(spec.shape()).isEqualTo(Shape.COLLECTION);
        assertThat(spec.typeArguments().get(0).nullable()).isTrue();
    }

    @Test
    void nullableListOfRequiredElements() throws Exception {
        NullabilitySpec spec = specOf("nullableListOfRequired");
        assertThat(spec.nullable()).isTrue();
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
    }

    @Test
    void setUsesCollectionShapeJustLikeList() throws Exception {
        NullabilitySpec spec = specOf("setOfRequired");
        assertThat(spec.shape()).isEqualTo(Shape.COLLECTION);
    }

    @Test
    void mapOfRequiredKeyAndValue() throws Exception {
        NullabilitySpec spec = specOf("mapOfRequiredToRequired");
        assertThat(spec.shape()).isEqualTo(Shape.MAP);
        assertThat(spec.typeArguments()).hasSize(2);
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
        assertThat(spec.typeArguments().get(1).nullable()).isFalse();
    }

    @Test
    void mapWithNullableKey() throws Exception {
        NullabilitySpec spec = specOf("mapOfNullableKeyToRequired");
        assertThat(spec.typeArguments().get(0).nullable()).isTrue();
        assertThat(spec.typeArguments().get(1).nullable()).isFalse();
    }

    @Test
    void mapWithNullableValue() throws Exception {
        NullabilitySpec spec = specOf("mapOfRequiredKeyToNullable");
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
        assertThat(spec.typeArguments().get(1).nullable()).isTrue();
    }

    @Test
    void arrayOfRequiredElements() throws Exception {
        NullabilitySpec spec = specOf("arrayOfRequired");
        assertThat(spec.shape()).isEqualTo(Shape.ARRAY);
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
    }

    @Test
    void arrayWithNullableElements() throws Exception {
        NullabilitySpec spec = specOf("arrayOfNullableElements");
        assertThat(spec.nullable()).isFalse();
        assertThat(spec.typeArguments().get(0).nullable()).isTrue();
    }

    @Test
    void nullableArrayOfRequiredElements() throws Exception {
        NullabilitySpec spec = specOf("nullableArrayOfRequiredElements");
        assertThat(spec.nullable()).isTrue();
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
    }

    @Test
    void optionalIsNeverItselfRequiredButHasAContentSpec() throws Exception {
        NullabilitySpec spec = specOf("optionalOfRequired");
        assertThat(spec.shape()).isEqualTo(Shape.OPTIONAL);
        assertThat(spec.typeArguments().get(0).nullable()).isFalse();
    }

    @Test
    void optionalOfNullableContent() throws Exception {
        NullabilitySpec spec = specOf("optionalOfNullable");
        assertThat(spec.typeArguments().get(0).nullable()).isTrue();
    }

    @Test
    void deeplyNestedGenericsRecurseFully() throws Exception {
        // Map<String, List<Set<String>>>
        NullabilitySpec spec = specOf("deeplyNested");
        assertThat(spec.shape()).isEqualTo(Shape.MAP);

        NullabilitySpec value = spec.typeArguments().get(1);
        assertThat(value.shape()).isEqualTo(Shape.COLLECTION); // List<Set<String>>

        NullabilitySpec set = value.typeArguments().get(0);
        assertThat(set.shape()).isEqualTo(Shape.COLLECTION); // Set<String>

        NullabilitySpec element = set.typeArguments().get(0);
        assertThat(element.shape()).isEqualTo(Shape.SCALAR);
        assertThat(element.nullable()).isFalse();
    }

    @Test
    void anArbitraryGenericWrapperFallsBackToScalar() throws Exception {
        NullabilitySpec spec = specOf("customGeneric");
        assertThat(spec.shape()).isEqualTo(Shape.SCALAR);
        assertThat(spec.typeArguments()).isEmpty();
    }
}
