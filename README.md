# jackson-jspecify

[![CI](https://github.com/haisi/jackson-jspecify/actions/workflows/ci.yml/badge.svg)](https://github.com/haisi/jackson-jspecify/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/li.selman.jackson-jspecify/jackson-jspecify)](https://central.sonatype.com/artifact/li.selman.jackson-jspecify/jackson-jspecify)
[![javadoc](https://javadoc.io/badge2/li.selman.jackson-jspecify/jackson-jspecify/javadoc.svg)](https://javadoc.io/doc/li.selman.jackson-jspecify/jackson-jspecify)
[![Coverage Status](https://coveralls.io/repos/github/haisi/jackson-jspecify/badge.svg?branch=main)](https://coveralls.io/github/haisi/jackson-jspecify?branch=main)
[![License](https://img.shields.io/github/license/haisi/jackson-jspecify)](LICENSE)

Project website: <https://haisi.github.io/jackson-jspecify/>

Runtime enforcement of [JSpecify](https://jspecify.dev) nullability for [Jackson 3](https://github.com/FasterXML/jackson).

JSpecify becomes the single source of truth for nullability: no more `@NotNull`,
`@JsonProperty(required = true)`, or hand-written null checks scattered across your DTOs. If a
class compiles clean under a JSpecify-aware tool like [NullAway](https://github.com/uber/NullAway),
jackson-jspecify makes sure the object graph Jackson hands you at runtime actually satisfies that
same contract — or deserialization fails with a standard Jackson exception.

```java
public record CreateUserRequest(
        String username,           // required
        String email,              // required
        @Nullable String nickname  // optional
) {}
```

```java
JsonMapper mapper = JsonMapper.builder()
        .addModule(new JSpecifyModule())
        .build();

mapper.readValue("""
    {"username": "ada", "email": "ada@example.com"}
    """, CreateUserRequest.class);
// -> CreateUserRequest[username=ada, email=ada@example.com, nickname=null]

mapper.readValue("""
    {"email": "ada@example.com"}
    """, CreateUserRequest.class);
// -> throws MismatchedInputException: missing required property "username"

mapper.readValue("""
    {"username": null, "email": "ada@example.com"}
    """, CreateUserRequest.class);
// -> throws InvalidNullException: invalid `null` value for property "username"
```

Using Spring Boot? Add the starter and there is nothing else to configure:

```xml
<dependency>
  <groupId>li.selman.jackson-jspecify</groupId>
  <artifactId>jackson-jspecify-spring-boot-starter</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Modules

| Module | Purpose |
|---|---|
| [`jackson-jspecify`](jackson-jspecify/) | The Jackson 3 integration: `JSpecifyModule`, the nullability SPI, and the default JSpecify-backed implementation. |
| [`jackson-jspecify-spring-boot-starter`](jackson-jspecify-spring-boot-starter/) | Spring Boot 4 autoconfiguration that registers `JSpecifyModule` on the auto-configured `JsonMapper`. Zero configuration. |

## Nullability semantics

Reference types are non-null by default. A reference becomes nullable only when annotated
`@org.jspecify.annotations.Nullable`. This applies uniformly at every level of a generic type:

| Declaration | Meaning |
|---|---|
| `String username` | required |
| `@Nullable String username` | optional |
| `List<String>` | required list, non-null elements |
| `List<@Nullable String>` | required list, nullable elements |
| `@Nullable List<String>` | nullable list, non-null elements |
| `@Nullable List<@Nullable String>` | nullable list, nullable elements |

The same rule recurses through `Set`, `Map` (key and value independently), arrays, and arbitrarily
nested generics — `Map<String, List<Set<User>>>` is validated at every level, and every nested DTO
validates its own properties too.

**Required precedence**, in order:

1. Explicit Jackson configuration (`@JsonProperty(required=...)`, `@JsonSetter`) — always wins.
2. JSpecify's `@Nullable`.
3. Default: non-null.

> **A `@JsonProperty` gotcha:** `@JsonProperty(required = false)` uses the *legacy* boolean
> attribute, which can't distinguish "explicitly false" from "left at its default" — Jackson treats
> it as no opinion at all in that case, and JSpecify still decides. Use
> `@JsonProperty(isRequired = OptBoolean.FALSE)` to unambiguously force a property optional despite
> what JSpecify says.

**Special cases:**

- **Primitives** are ignored entirely — a `@Nullable` primitive isn't a meaningful JSpecify concept,
  and Jackson already leaves a missing primitive at its default (`0`/`false`) without failing.
- **`Optional<T>`** is never required: a missing or `null` `Optional` property becomes
  `Optional.empty()`, regardless of JSpecify annotations (an explicit
  `@JsonProperty(required=true)` still overrides this).
- **Top-level bare generic reads** (e.g. `mapper.readValue(json, List.class)` with no enclosing
  DTO) aren't validated — there's no declaration site to read `@Nullable` from. Validation applies
  to anything reachable through a DTO property, which covers every example above.

## Design

Two Jackson 3 extension points do all the work — no deserialization is replaced or forked:

- **`AnnotationIntrospector`** answers Jackson's own `hasRequiredMarker`/`findSetterInfo` questions
  from JSpecify, registered as a fallback behind Jackson's own introspector so explicit
  configuration always wins. Missing required properties fail via Jackson's native
  required-property machinery; an explicit `null` fails via `Nulls.FAIL`.
- **`ValueDeserializerModifier`** wraps each bean's own deserializer to close one native gap
  (a required field/setter property — not a constructor/record parameter — that is simply *absent*
  isn't natively rejected by Jackson 3) and to recursively validate generic content
  (`List`/`Set`/`Map`/array/`Optional`, at any depth) once construction completes.

Nullability decisions never hardcode JSpecify — they go through a small SPI:

```java
public interface NullabilityInspector {
    boolean isNullable(AnnotatedType type);
}
```

`JSpecifyNullabilityInspector` is the default implementation. Passing a different one to
`new JSpecifyModule(NullabilityInspector)` swaps the annotation model (Jakarta Bean Validation,
Checker Framework, JetBrains annotations, …) without touching any Jackson-facing code.

`TypeModifier` — another extension point Jackson offers — is deliberately not used: it reshapes how
Jackson *models* a type (e.g. treating a custom class as list-like), not how it's validated, so it
doesn't fit this problem.

## Performance

Nullability lookups happen once per bean type, at deserializer-construction time, not once per
deserialized instance — Jackson already caches deserializers per `JavaType`, so `NullabilitySpec`
trees and required-property lists are computed once and reused for every value read through that
type afterward. The reflective accessors used to re-read a property's value after construction are
unlocked (`setAccessible`) once, at that same construction time, not on every read.

No dedicated benchmark harness is included yet (tracked as a follow-up) — the caching strategy
above is a design guarantee, not a measured number, and this README won't claim one it hasn't run.

## Native image

Nothing here is fundamentally incompatible with GraalVM native image, but it hasn't been verified
against one yet. `JSpecifyValueDeserializerModifier` reads each required/generic property back out
via reflection (`AnnotatedMember.getValue`) after construction; running under `native-image` without
the [tracing agent](https://www.graalvm.org/latest/reference-manual/native-image/metadata/AutomaticMetadataCollection/)
(or equivalent manual reflect-config) to register those accessors will likely need attention. This
is called out here rather than left as a silent gap — treat it as untested, not unsupported.

## Contributing

Issues and pull requests are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md). See
[RELEASING.md](RELEASING.md) for how versions are cut.

## License

Apache License 2.0, see [LICENSE](LICENSE).
