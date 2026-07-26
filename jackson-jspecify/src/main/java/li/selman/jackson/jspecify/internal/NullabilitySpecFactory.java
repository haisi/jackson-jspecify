package li.selman.jackson.jspecify.internal;

import java.lang.reflect.AnnotatedArrayType;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import li.selman.jackson.jspecify.internal.NullabilitySpec.Shape;
import li.selman.jackson.jspecify.spi.NullabilityInspector;

/**
 * Builds a {@link NullabilitySpec} tree from a {@link java.lang.reflect.AnnotatedType}, recursing
 * into {@code List}/{@code Set}/{@code Collection}, {@code Map}, arrays, and {@code Optional} type
 * arguments to arbitrary depth (e.g. {@code Map<String, List<Set<User>>>}).
 *
 * <p>Every nullability decision is delegated to a single {@link NullabilityInspector} call per
 * node — this class only walks the {@code AnnotatedType} structure and interprets which generic
 * shape each node is; it never itself decides what makes a type nullable.
 *
 * <p>A nested bean type (anything that isn't one of the shapes above) is left as
 * {@link Shape#SCALAR} with no type arguments: its own properties, including any further nested
 * generics, are validated independently when Jackson constructs that bean, since every bean
 * deserializer goes through the same {@link JSpecifyValueDeserializerModifier}. Recursing into
 * arbitrary POJO fields here would duplicate that validation.
 */
final class NullabilitySpecFactory {

    private final NullabilityInspector inspector;

    NullabilitySpecFactory(NullabilityInspector inspector) {
        this.inspector = Objects.requireNonNull(inspector, "inspector");
    }

    NullabilitySpec create(AnnotatedType type) {
        boolean nullable = inspector.isNullable(type);
        Class<?> rawType = AnnotatedTypes.rawClassOf(type);

        if (type instanceof AnnotatedArrayType arrayType) {
            AnnotatedType componentType = arrayType.getAnnotatedGenericComponentType();
            return new NullabilitySpec(nullable, rawType, Shape.ARRAY, List.of(create(componentType)));
        }

        if (type instanceof AnnotatedParameterizedType parameterized) {
            // Java's type system guarantees a parameterized type's argument count always matches
            // its raw type's declared arity (you cannot write `Optional<String, Integer>`), so
            // there is no length mismatch to guard against here.
            AnnotatedType[] typeArguments = parameterized.getAnnotatedActualTypeArguments();

            if (rawType == Optional.class) {
                return new NullabilitySpec(nullable, rawType, Shape.OPTIONAL, List.of(create(typeArguments[0])));
            }
            if (Map.class.isAssignableFrom(rawType)) {
                return new NullabilitySpec(
                        nullable, rawType, Shape.MAP, List.of(create(typeArguments[0]), create(typeArguments[1])));
            }
            if (Collection.class.isAssignableFrom(rawType)) {
                return new NullabilitySpec(nullable, rawType, Shape.COLLECTION, List.of(create(typeArguments[0])));
            }
        }

        return new NullabilitySpec(nullable, rawType, Shape.SCALAR, List.of());
    }
}
