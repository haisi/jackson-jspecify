package li.selman.jackson.jspecify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Direct/registered-module tests for the parts of {@link PropertyValidatingDeserializer} that
 * ordinary DTOs deserialized through {@link li.selman.jackson.jspecify.JSpecifyModule} never
 * exercise: the {@code newDelegatingInstance} hook Jackson only calls when a delegatee is replaced
 * during contextual resolution, the "deserialize into an existing instance" overload used by
 * {@code ObjectReader.readerForUpdating}, and the defensive null-bean guard.
 */
class PropertyValidatingDeserializerTest {

    static class Box {
        String value = "default";
    }

    private static ValueDeserializer<Box> constant(@Nullable Box value) {
        return new ValueDeserializer<>() {
            @Override
            public @Nullable Box deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
                p.skipChildren();
                return value;
            }

            @Override
            public Class<?> handledType() {
                // DelegatingDeserializer's constructor derives its own handled type from this.
                return Box.class;
            }
        };
    }

    @Test
    void newDelegatingInstanceReturnsAFreshWrapperAroundTheNewDelegatee() {
        List<PropertyValidation> validations = List.of();
        PropertyValidatingDeserializer original = new PropertyValidatingDeserializer(constant(new Box()), validations);

        ValueDeserializer<?> replacement = original.newDelegatingInstance(constant(new Box()));

        assertThat(replacement)
                .isInstanceOf(PropertyValidatingDeserializer.class)
                .isNotSameAs(original);
    }

    // PropertyValidatingDeserializer extends DelegatingDeserializer, which is a raw
    // ValueDeserializer<Object> - SimpleModule.addDeserializer wants ValueDeserializer<? extends T>,
    // so registering it for a specific type needs an unchecked cast, same as Jackson's own internal
    // uses of DelegatingDeserializer subclasses.
    @SuppressWarnings("unchecked")
    private static SimpleModule registering(Class<Box> type, PropertyValidatingDeserializer deserializer) {
        return new SimpleModule()
                .addDeserializer(type, (ValueDeserializer<? extends Box>) (ValueDeserializer<?>) deserializer);
    }

    @Test
    void deserializeIntoAnExistingValueStillGoesThroughValidation() {
        Box replacement = new Box();
        PropertyValidatingDeserializer deserializer =
                new PropertyValidatingDeserializer(constant(replacement), List.of());
        JsonMapper mapper = JsonMapper.builder()
                .addModule(registering(Box.class, deserializer))
                .build();

        Box result = mapper.readerForUpdating(new Box()).readValue("{}");

        assertThat(result).isSameAs(replacement);
    }

    @Test
    void aNullBeanFromTheDelegateeIsPassedThroughWithoutValidating() {
        PropertyValidatingDeserializer deserializer = new PropertyValidatingDeserializer(constant(null), List.of());
        JsonMapper mapper = JsonMapper.builder()
                .addModule(registering(Box.class, deserializer))
                .build();

        Box result = mapper.readValue("{}", Box.class);

        assertThat(result).isNull();
    }
}
