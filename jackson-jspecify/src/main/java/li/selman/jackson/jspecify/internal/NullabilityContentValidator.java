package li.selman.jackson.jspecify.internal;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.PropertyName;
import tools.jackson.databind.exc.InvalidNullException;

/**
 * Recursively validates an already-deserialized value against a {@link NullabilitySpec}, rejecting
 * {@code null} wherever the spec says it isn't allowed — at any depth of {@code List}/{@code Set},
 * {@code Map} keys/values, array elements, or {@code Optional} content.
 *
 * <p>A nested bean value is not walked any further here (its {@link NullabilitySpec} is a childless
 * {@code SCALAR}): it already validated its own properties when Jackson constructed it, since every
 * bean deserializer is wrapped the same way. This class only recurses through the generic container
 * shapes {@link NullabilitySpecFactory} recognizes.
 */
final class NullabilityContentValidator {

    private NullabilityContentValidator() {}

    /**
     * Validates the contents of {@code value} against {@code spec}, assuming {@code value} itself
     * is already known non-null (its own root nullability is a separate, precedence-aware decision
     * made elsewhere — see {@link JSpecifyAnnotationIntrospector}). Does nothing for a
     * {@link NullabilitySpec.Shape#SCALAR} spec.
     */
    static void validateContents(
            Object value, NullabilitySpec spec, PropertyName propertyName, DeserializationContext ctxt) {
        // An if-else chain rather than a switch expression over Shape: javac compiles an exhaustive
        // arrow-syntax switch over an enum to a lookup table with a synthetic, genuinely
        // unreachable "no match" branch that JaCoCo still counts against branch coverage. A plain
        // chain of reference comparisons doesn't generate that extra branch.
        NullabilitySpec.Shape shape = spec.shape();
        if (shape == NullabilitySpec.Shape.COLLECTION) {
            NullabilitySpec elementSpec = spec.typeArguments().get(0);
            for (Object element : (Collection<?>) value) {
                validate(element, elementSpec, propertyName, ctxt);
            }
        } else if (shape == NullabilitySpec.Shape.MAP) {
            NullabilitySpec keySpec = spec.typeArguments().get(0);
            NullabilitySpec valueSpec = spec.typeArguments().get(1);
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                validate(entry.getKey(), keySpec, propertyName, ctxt);
                validate(entry.getValue(), valueSpec, propertyName, ctxt);
            }
        } else if (shape == NullabilitySpec.Shape.ARRAY) {
            NullabilitySpec elementSpec = spec.typeArguments().get(0);
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                validate(Array.get(value, i), elementSpec, propertyName, ctxt);
            }
        } else if (shape == NullabilitySpec.Shape.OPTIONAL) {
            NullabilitySpec contentSpec = spec.typeArguments().get(0);
            ((Optional<?>) value).ifPresent(content -> validate(content, contentSpec, propertyName, ctxt));
        }
        // else SCALAR: nothing to recurse into.
    }

    /** Validates {@code value} itself against {@code spec}, then recurses into its contents. */
    private static void validate(
            Object value, NullabilitySpec spec, PropertyName propertyName, DeserializationContext ctxt) {
        if (value == null) {
            if (!spec.nullable()) {
                throw InvalidNullException.from(ctxt, propertyName, ctxt.constructType(spec.rawType()));
            }
            return;
        }
        validateContents(value, spec, propertyName, ctxt);
    }
}
