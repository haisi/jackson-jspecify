package li.selman.jackson.jspecify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.OptBoolean;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Required precedence: explicit Jackson configuration wins, then JSpecify annotations, then
 * default non-null. These tests exercise both directions of explicit Jackson config overriding
 * what JSpecify alone would otherwise imply.
 */
class JSpecifyModulePrecedenceTest {

    private final JsonMapper mapper =
            JsonMapper.builder().addModule(new JSpecifyModule()).build();

    // @JsonProperty's legacy `required` boolean can't distinguish "explicitly false" from "unset"
    // (both are `false`), so Jackson's own introspector treats plain `required = false` as no
    // opinion at all and lets JSpecify still decide. `isRequired = OptBoolean.FALSE` is the
    // unambiguous way to explicitly mark a property optional.
    record ExplicitlyOptionalDespiteNonNull(
            @JsonProperty(isRequired = OptBoolean.FALSE) String username, String email) {}

    record ExplicitlyRequiredDespiteNullable(
            @JsonProperty(required = true) @Nullable String username) {}

    static class Ctor {
        final @Nullable String value;

        @JsonCreator
        Ctor(@JsonProperty(value = "value", required = true) @Nullable String value) {
            this.value = value;
        }
    }

    @Test
    void explicitJsonPropertyRequiredFalseOverridesDefaultNonNull() {
        ExplicitlyOptionalDespiteNonNull result =
                mapper.readValue("{\"email\":\"a@b.com\"}", ExplicitlyOptionalDespiteNonNull.class);
        assertThat(result.username()).isNull();
    }

    @Test
    void unrelatedRequiredPropertyIsStillEnforcedWhenSiblingIsExplicitlyOptional() {
        assertThatThrownBy(() -> mapper.readValue("{\"username\":\"ada\"}", ExplicitlyOptionalDespiteNonNull.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void explicitJsonPropertyRequiredTrueOverridesNullableMissing() {
        assertThatThrownBy(() -> mapper.readValue("{}", ExplicitlyRequiredDespiteNullable.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void explicitJsonPropertyRequiredTrueOverridesNullableNullValue() {
        assertThatThrownBy(() -> mapper.readValue("{\"username\":null}", ExplicitlyRequiredDespiteNullable.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void explicitRequiredTrueAppliesToConstructorParameterDespiteNullableAnnotation() {
        assertThatThrownBy(() -> mapper.readValue("{}", Ctor.class)).isInstanceOf(MismatchedInputException.class);
    }
}
