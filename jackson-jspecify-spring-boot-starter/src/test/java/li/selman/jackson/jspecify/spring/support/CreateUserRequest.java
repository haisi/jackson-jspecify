package li.selman.jackson.jspecify.spring.support;

import org.jspecify.annotations.Nullable;

/** The example DTO from the jackson-jspecify README/spec, used by {@link UserController}. */
public record CreateUserRequest(
        String username, String email, @Nullable String nickname) {}
