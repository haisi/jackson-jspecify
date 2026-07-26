package li.selman.jackson.jspecify.spi;

import java.lang.reflect.AnnotatedType;

/**
 * Decides whether a single {@link AnnotatedType} use is allowed to hold {@code null}.
 *
 * <p>An {@code AnnotatedType} represents one <em>use</em> of a type, not a declaration: the type of
 * a field, the return type of a getter, the type of a constructor parameter, or one type argument
 * of a parameterized type (e.g. the {@code String} in {@code List<@Nullable String>}). Implementing
 * this interface against {@link AnnotatedType} rather than against a field, method, or class lets a
 * single implementation answer both "is this property nullable" and "is this generic type argument
 * nullable" questions, since both are just different {@code AnnotatedType} nodes in the same tree.
 *
 * <p>This is the single extension point jackson-jspecify uses to decide nullability. It exists so
 * that the Jackson integration never depends on JSpecify types directly: swapping in a different
 * {@link NullabilityInspector} (for Jakarta Bean Validation annotations, the Checker Framework, or
 * JetBrains annotations, for example) does not require touching any Jackson-facing code.
 */
public interface NullabilityInspector {

    /**
     * Returns {@code true} if {@code type} is allowed to hold {@code null}.
     *
     * <p>Implementations should return {@code false} (non-null, i.e. required) unless they find
     * explicit evidence that the type use is nullable. This matches JSpecify's own default: a
     * reference type is non-null unless annotated otherwise.
     *
     * @param type the type use to inspect; never {@code null}
     * @return {@code true} if {@code null} is a legal value for this type use
     */
    boolean isNullable(AnnotatedType type);
}
