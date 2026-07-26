package li.selman.jackson.jspecify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.InvalidNullException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Task 6's broader coverage matrix: inheritance, nested (non-generic) DTOs, and {@code Optional}
 * end to end. Records/JavaBeans/collections/maps/arrays/nested generics/precedence are already
 * covered by {@link JSpecifyModulePropertyTest}, {@link JSpecifyModuleContentValidationTest}, and
 * {@link JSpecifyModulePrecedenceTest} respectively; this class fills the remaining gaps.
 */
class JSpecifyModuleExtensiveTest {

    private final JsonMapper mapper =
            JsonMapper.builder().addModule(new JSpecifyModule()).build();

    static class BaseUser {
        private String id;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }
    }

    static class ExtendedUser extends BaseUser {
        private @Nullable String nickname;

        public @Nullable String getNickname() {
            return nickname;
        }

        public void setNickname(@Nullable String nickname) {
            this.nickname = nickname;
        }
    }

    record Address(String city, @Nullable String zip) {}

    record Person(String name, Address address) {}

    record PersonWithOptionalAddress(String name, @Nullable Address address) {}

    record WithOptional(String name, Optional<String> nickname) {}

    @Test
    void inheritedRequiredPropertyIsEnforcedOnSubclass() {
        assertThatThrownBy(() -> mapper.readValue("{\"nickname\":\"x\"}", ExtendedUser.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void inheritedRequiredPropertyRejectsNullOnSubclass() {
        assertThatThrownBy(() -> mapper.readValue("{\"id\":null,\"nickname\":\"x\"}", ExtendedUser.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void subclassOwnNullablePropertyMayBeMissing() {
        ExtendedUser user = mapper.readValue("{\"id\":\"1\"}", ExtendedUser.class);
        assertThat(user.getId()).isEqualTo("1");
        assertThat(user.getNickname()).isNull();
    }

    @Test
    void missingRequiredNestedDtoFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"name\":\"ada\"}", Person.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void nestedDtoValidatesItsOwnRequiredProperty() {
        assertThatThrownBy(() -> mapper.readValue("{\"name\":\"ada\",\"address\":{\"zip\":\"1\"}}", Person.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void nestedDtoValidatesItsOwnNullProperty() {
        assertThatThrownBy(() ->
                        mapper.readValue("{\"name\":\"ada\",\"address\":{\"city\":null,\"zip\":\"1\"}}", Person.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void nestedDtoWithNullableFieldMayBeMissingButStillValidatesWhenPresent() {
        PersonWithOptionalAddress ok = mapper.readValue("{\"name\":\"ada\"}", PersonWithOptionalAddress.class);
        assertThat(ok.address()).isNull();

        assertThatThrownBy(() -> mapper.readValue(
                        "{\"name\":\"ada\",\"address\":{\"zip\":\"1\"}}", PersonWithOptionalAddress.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void missingOptionalBecomesEmpty() {
        WithOptional result = mapper.readValue("{\"name\":\"ada\"}", WithOptional.class);
        assertThat(result.nickname()).isEmpty();
    }

    @Test
    void presentOptionalHoldsTheValue() {
        WithOptional result = mapper.readValue("{\"name\":\"ada\",\"nickname\":\"a\"}", WithOptional.class);
        assertThat(result.nickname()).contains("a");
    }

    @Test
    void explicitNullForOptionalDoesNotFail() {
        WithOptional result = mapper.readValue("{\"name\":\"ada\",\"nickname\":null}", WithOptional.class);
        assertThat(result.nickname()).isEmpty();
    }
}
