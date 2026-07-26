package li.selman.jackson.jspecify.internal;

import java.util.List;

/**
 * An immutable, recursive description of a single {@link java.lang.reflect.AnnotatedType}'s
 * nullability, mirroring its generic structure.
 *
 * <p>{@code nullable} answers whether this exact type use may hold {@code null}. {@code shape}
 * says how to interpret {@code typeArguments}:
 *
 * <ul>
 *   <li>{@link Shape#SCALAR} — no generic structure this library validates into (a plain type, or a
 *       nested bean type, which validates itself independently when Jackson constructs it).
 *       {@code typeArguments} is empty.
 *   <li>{@link Shape#COLLECTION} — {@code List}/{@code Set}/{@code Collection}. One element:
 *       {@code typeArguments.get(0)} is the element spec.
 *   <li>{@link Shape#MAP} — two elements: key spec then value spec.
 *   <li>{@link Shape#ARRAY} — one element: the component spec.
 *   <li>{@link Shape#OPTIONAL} — one element: the spec of the value the {@code Optional} may
 *       contain.
 * </ul>
 */
record NullabilitySpec(boolean nullable, Shape shape, List<NullabilitySpec> typeArguments) {

    enum Shape {
        SCALAR,
        COLLECTION,
        MAP,
        ARRAY,
        OPTIONAL
    }

    static NullabilitySpec scalar(boolean nullable) {
        return new NullabilitySpec(nullable, Shape.SCALAR, List.of());
    }
}
