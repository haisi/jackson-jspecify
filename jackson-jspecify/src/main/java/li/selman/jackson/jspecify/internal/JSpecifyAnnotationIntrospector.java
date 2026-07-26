package li.selman.jackson.jspecify.internal;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.lang.reflect.AnnotatedType;
import java.util.Objects;
import java.util.Optional;
import li.selman.jackson.jspecify.spi.NullabilityInspector;
import org.jspecify.annotations.Nullable;
import tools.jackson.core.Version;
import tools.jackson.databind.AnnotationIntrospector;
import tools.jackson.databind.cfg.MapperConfig;
import tools.jackson.databind.introspect.Annotated;
import tools.jackson.databind.introspect.AnnotatedMember;

/**
 * Answers Jackson's own "is this required" and "how should null be handled" questions using a
 * {@link NullabilityInspector} instead of (or in addition to) {@code @JsonProperty(required=...)}.
 *
 * <p>This introspector is meant to be registered as the <em>fallback</em> in an
 * {@link AnnotationIntrospector#pair(AnnotationIntrospector, AnnotationIntrospector) pair}, behind
 * Jackson's own {@code JacksonAnnotationIntrospector}. Both {@link #hasRequiredMarker} and
 * {@link #findSetterInfo} are only consulted by Jackson when the primary introspector has no
 * explicit answer (no {@code @JsonProperty(required=...)} / {@code @JsonSetter} present) — which is
 * exactly the required precedence: explicit Jackson configuration wins, JSpecify annotations decide
 * otherwise, and an unannotated reference type defaults to non-null.
 *
 * <p>Primitive properties are left alone entirely (both methods return {@code null} for them):
 * a {@code @Nullable} primitive is not a meaningful JSpecify concept, and Jackson already leaves a
 * missing primitive at its default ({@code 0}/{@code false}) without failing.
 *
 * <p>{@code java.util.Optional<T>} properties are always treated as nullable at this tier: a missing
 * or {@code null} {@code Optional} property is never rejected by this introspector (Jackson's own
 * built-in handling turns both into {@code Optional.empty()}). An explicit
 * {@code @JsonProperty(required=true)} on an {@code Optional} field still overrides this, since that
 * is resolved by the primary introspector before this one is ever consulted.
 */
public final class JSpecifyAnnotationIntrospector extends AnnotationIntrospector {

    private final NullabilityInspector inspector;

    public JSpecifyAnnotationIntrospector(NullabilityInspector inspector) {
        this.inspector = Objects.requireNonNull(inspector, "inspector");
    }

    @Override
    public Version version() {
        return Version.unknownVersion();
    }

    // Jackson's own AnnotationIntrospector declares these two return types as plain Boolean /
    // JsonSetter.Value with no @Nullable NullAway can see, even though returning null is Jackson's
    // own documented "no opinion, ask the next introspector" convention for both hooks (that's
    // exactly what "null == null ? null : ..." expresses below). Not a real nullness bug -
    // NullAway just has no way to know Jackson's own contract here.
    @SuppressWarnings("NullAway")
    @Override
    public Boolean hasRequiredMarker(MapperConfig<?> config, AnnotatedMember member) {
        Boolean nullable = isNullable(member);
        return nullable == null ? null : !nullable;
    }

    /**
     * Rejects an explicit {@code null} value for any property the <em>fully resolved</em>
     * {@link #hasRequiredMarker} considers required.
     *
     * <p>This deliberately re-queries {@code config.getAnnotationIntrospector()} (the whole
     * introspector chain, not just {@code this}) rather than repeating this class's own
     * JSpecify-based decision. {@code hasRequiredMarker} and {@code findSetterInfo} are answered by
     * different parts of {@code JacksonAnnotationIntrospector} — an explicit
     * {@code @JsonProperty(isRequired=...)} affects only the former, while {@code @JsonSetter}
     * affects only the latter — so computing this independently would let a property Jackson's own
     * configuration marked optional still reject {@code null} because JSpecify alone considered it
     * required. Asking the resolved chain keeps both hooks answering with the same verdict.
     */
    @SuppressWarnings("NullAway") // see the comment on hasRequiredMarker above
    @Override
    public JsonSetter.Value findSetterInfo(MapperConfig<?> config, Annotated annotated) {
        if (!(annotated instanceof AnnotatedMember member)) {
            return null;
        }
        Boolean required = config.getAnnotationIntrospector().hasRequiredMarker(config, member);
        return Boolean.TRUE.equals(required) ? JsonSetter.Value.forValueNulls(Nulls.FAIL) : null;
    }

    /**
     * Returns whether {@code member}'s own declared type is nullable, or {@code null} if the member
     * is a primitive and should be left entirely alone.
     */
    private @Nullable Boolean isNullable(AnnotatedMember member) {
        AnnotatedType type = AnnotatedTypes.rootTypeOf(member);
        Class<?> rawType = AnnotatedTypes.rawClassOf(type);
        if (rawType.isPrimitive()) {
            return null;
        }
        if (rawType == Optional.class) {
            return true;
        }
        return inspector.isNullable(type);
    }
}
