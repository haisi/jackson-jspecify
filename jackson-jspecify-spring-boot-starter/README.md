# jackson-jspecify-spring-boot-starter

Zero-configuration Spring Boot 4 integration for [`jackson-jspecify`](../jackson-jspecify/). See the
[root README](../README.md) for the full picture.

## Install

```xml
<dependency>
  <groupId>li.selman.jackson-jspecify</groupId>
  <artifactId>jackson-jspecify-spring-boot-starter</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

That's the entire setup. `JacksonJSpecifyAutoConfiguration` contributes a
`JsonMapperBuilderCustomizer` bean that adds `JSpecifyModule` to the auto-configured `JsonMapper` —
the same extension point Spring Boot's own Jackson autoconfiguration uses internally. No
`ObjectMapper`/`JsonMapper` bean is replaced or post-processed.

```java
public record CreateUserRequest(String username, String email, @Nullable String nickname) {}

@RestController
class UserController {
    @PostMapping("/users")
    ResponseEntity<CreateUserRequest> createUser(@RequestBody CreateUserRequest request) {
        return ResponseEntity.ok(request);
    }
}
```

A `POST /users` with a missing or `null` `username`/`email` returns `400 Bad Request` — Spring's
default exception handling already maps Jackson's deserialization exceptions that way, so no extra
`@ExceptionHandler` is needed.

## Opting out

To disable it entirely, exclude the autoconfiguration the standard Spring Boot way:

```java
@SpringBootApplication(exclude = JacksonJSpecifyAutoConfiguration.class)
```

To use a different `NullabilityInspector` than the JSpecify default, define your own
`JsonMapperBuilderCustomizer` bean (Spring collects and applies every bean of that type, so it
coexists with this starter's) or exclude this autoconfiguration and register `JSpecifyModule`
yourself.
