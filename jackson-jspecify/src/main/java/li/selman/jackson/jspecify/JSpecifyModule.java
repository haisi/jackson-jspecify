package li.selman.jackson.jspecify;

import java.util.Objects;
import li.selman.jackson.jspecify.internal.JSpecifyAnnotationIntrospector;
import li.selman.jackson.jspecify.internal.JSpecifyValueDeserializerModifier;
import li.selman.jackson.jspecify.spi.JSpecifyNullabilityInspector;
import li.selman.jackson.jspecify.spi.NullabilityInspector;
import tools.jackson.core.Version;
import tools.jackson.databind.JacksonModule;

/**
 * Registers runtime enforcement of JSpecify nullability on a {@code JsonMapper}/{@code ObjectMapper}.
 *
 * <pre>{@code
 * JsonMapper mapper = JsonMapper.builder()
 *         .addModule(new JSpecifyModule())
 *         .build();
 * }</pre>
 *
 * <p>By default, nullability is decided by {@link JSpecifyNullabilityInspector}: a reference type is
 * required unless annotated {@link org.jspecify.annotations.Nullable @Nullable}. Pass a different
 * {@link NullabilityInspector} to {@link #JSpecifyModule(NullabilityInspector)} to source nullability
 * from another annotation model instead.
 *
 * <p>This module never overrides explicit Jackson configuration: an explicit
 * {@code @JsonProperty(required=...)} or {@code @JsonSetter} always takes precedence over what the
 * {@link NullabilityInspector} reports, per jackson-jspecify's required precedence (explicit Jackson
 * configuration, then JSpecify annotations, then default non-null).
 */
public final class JSpecifyModule extends JacksonModule {

    private final NullabilityInspector inspector;

    /** Creates a module that uses {@link JSpecifyNullabilityInspector} to decide nullability. */
    public JSpecifyModule() {
        this(JSpecifyNullabilityInspector.INSTANCE);
    }

    /** Creates a module that uses {@code inspector} to decide nullability. */
    public JSpecifyModule(NullabilityInspector inspector) {
        this.inspector = Objects.requireNonNull(inspector, "inspector");
    }

    @Override
    public String getModuleName() {
        return "JSpecifyModule";
    }

    @Override
    public Version version() {
        return Version.unknownVersion();
    }

    @Override
    public void setupModule(SetupContext context) {
        context.appendAnnotationIntrospector(new JSpecifyAnnotationIntrospector(inspector));
        context.addDeserializerModifier(new JSpecifyValueDeserializerModifier(inspector));
    }
}
