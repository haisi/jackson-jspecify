package li.selman.jackson.jspecify.internal;

import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import tools.jackson.databind.introspect.AnnotatedField;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.introspect.AnnotatedMethod;
import tools.jackson.databind.introspect.AnnotatedParameter;

/**
 * Resolves the {@link java.lang.reflect.AnnotatedType} a Jackson {@link AnnotatedMember}
 * declares, uniformly across fields, getters, setters, and constructor/factory parameters.
 *
 * <p>Jackson's {@link tools.jackson.databind.JavaType} is built from {@link java.lang.reflect.Type}
 * and therefore never carries {@code TYPE_USE} annotations on generic type arguments (a
 * {@code List<String>} and a {@code List<@Nullable String>} produce identical {@code JavaType}s).
 * Nullability must instead always be read off the original {@code AnnotatedType}, which this class
 * centralizes so the rest of the library never has to branch on the concrete {@code AnnotatedMember}
 * subtype.
 */
final class AnnotatedTypes {

    private AnnotatedTypes() {}

    static AnnotatedType rootTypeOf(AnnotatedMember member) {
        if (member instanceof AnnotatedField field) {
            return field.getAnnotated().getAnnotatedType();
        }
        if (member instanceof AnnotatedParameter parameter) {
            Executable executable = (Executable) parameter.getMember();
            return executable.getAnnotatedParameterTypes()[parameter.getIndex()];
        }
        if (member instanceof AnnotatedMethod method) {
            Method reflected = method.getAnnotated();
            return reflected.getParameterCount() == 0
                    ? reflected.getAnnotatedReturnType()
                    : reflected.getAnnotatedParameterTypes()[0];
        }
        throw new IllegalArgumentException("Unsupported annotated member type: " + member.getClass());
    }

    /**
     * Returns the raw class {@code type} denotes.
     *
     * <p>Deliberately not {@code AnnotatedMember.getRawType()}: for a setter-backed
     * {@code AnnotatedMethod}, that returns the method's own return type ({@code void}, whose
     * {@code isPrimitive()} is {@code true}) rather than the property type carried by its
     * parameter. Resolving the raw class from the {@link #rootTypeOf} result instead is correct
     * for fields, getters, setters, and constructor parameters alike.
     */
    static Class<?> rawClassOf(AnnotatedType type) {
        Type raw = type.getType();
        if (raw instanceof Class<?> clazz) {
            return clazz;
        }
        if (raw instanceof ParameterizedType parameterized) {
            return (Class<?>) parameterized.getRawType();
        }
        // Arrays and type variables are never primitive/Optional; callers only ask this for
        // primitive/Optional detection, so a non-specific reference marker suffices.
        return Object.class;
    }
}
