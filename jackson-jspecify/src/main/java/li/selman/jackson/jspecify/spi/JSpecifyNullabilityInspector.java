package li.selman.jackson.jspecify.spi;

import java.lang.reflect.AnnotatedType;
import org.jspecify.annotations.Nullable;

/**
 * Default {@link NullabilityInspector} that treats a type use as nullable exactly when it carries
 * {@link org.jspecify.annotations.Nullable @Nullable} ({@code TYPE_USE}, so this works identically
 * for a field's own type and for a nested generic type argument).
 *
 * <p>This is the implementation {@link li.selman.jackson.jspecify.JSpecifyModule} uses unless a
 * different {@link NullabilityInspector} is supplied.
 */
public final class JSpecifyNullabilityInspector implements NullabilityInspector {

    /** Shared stateless instance; this inspector holds no state, so one instance suffices. */
    public static final JSpecifyNullabilityInspector INSTANCE = new JSpecifyNullabilityInspector();

    public JSpecifyNullabilityInspector() {}

    @Override
    public boolean isNullable(AnnotatedType type) {
        return type.isAnnotationPresent(Nullable.class);
    }
}
