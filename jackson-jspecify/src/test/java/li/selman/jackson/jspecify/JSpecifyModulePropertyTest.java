package li.selman.jackson.jspecify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.InvalidNullException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

class JSpecifyModulePropertyTest {

    private final JsonMapper mapper =
            JsonMapper.builder().addModule(new JSpecifyModule()).build();

    record UserRecord(String username, @Nullable String nickname) {}

    static class UserCtor {
        private final String username;
        private final @Nullable String nickname;

        @JsonCreator
        UserCtor(@JsonProperty("username") String username, @JsonProperty("nickname") @Nullable String nickname) {
            this.username = username;
            this.nickname = nickname;
        }

        public String getUsername() {
            return username;
        }

        public @Nullable String getNickname() {
            return nickname;
        }
    }

    static class UserBean {
        private String username;
        private @Nullable String nickname;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public @Nullable String getNickname() {
            return nickname;
        }

        public void setNickname(@Nullable String nickname) {
            this.nickname = nickname;
        }
    }

    @Test
    void record_validRequestSucceeds() {
        UserRecord user = mapper.readValue("{\"username\":\"ada\",\"nickname\":\"a\"}", UserRecord.class);
        assertThat(user.username()).isEqualTo("ada");
        assertThat(user.nickname()).isEqualTo("a");
    }

    @Test
    void record_missingRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"nickname\":\"a\"}", UserRecord.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void record_nullRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"username\":null,\"nickname\":\"a\"}", UserRecord.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void record_missingNullableSucceeds() {
        UserRecord user = mapper.readValue("{\"username\":\"ada\"}", UserRecord.class);
        assertThat(user.nickname()).isNull();
    }

    @Test
    void record_nullNullableSucceeds() {
        UserRecord user = mapper.readValue("{\"username\":\"ada\",\"nickname\":null}", UserRecord.class);
        assertThat(user.nickname()).isNull();
    }

    @Test
    void constructorCreator_missingRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"nickname\":\"a\"}", UserCtor.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void constructorCreator_nullRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"username\":null,\"nickname\":\"a\"}", UserCtor.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void javaBean_missingRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"nickname\":\"a\"}", UserBean.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void javaBean_nullRequiredFails() {
        assertThatThrownBy(() -> mapper.readValue("{\"username\":null,\"nickname\":\"a\"}", UserBean.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void javaBean_nullableMissingAndNullSucceed() {
        UserBean a = mapper.readValue("{\"username\":\"ada\"}", UserBean.class);
        assertThat(a.getNickname()).isNull();

        UserBean b = mapper.readValue("{\"username\":\"ada\",\"nickname\":null}", UserBean.class);
        assertThat(b.getNickname()).isNull();
    }
}
