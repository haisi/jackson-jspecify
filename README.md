# jackson-jspecify

Runtime enforcement of [JSpecify](https://jspecify.dev) nullability for [Jackson 3](https://github.com/FasterXML/jackson).

> **Status:** under active development. API surface described here targets the `0.1.0-SNAPSHOT`
> milestone and may still change.

JSpecify becomes the single source of truth for nullability: no more `@NotNull`,
`@JsonProperty(required = true)`, or hand-written null checks scattered across your DTOs. If a
class compiles clean under a JSpecify-aware tool like NullAway, jackson-jspecify makes sure the
object graph Jackson hands you at runtime actually satisfies that same contract — or deserialization
fails with a standard Jackson exception.

See the module READMEs for details:

- [`jackson-jspecify`](jackson-jspecify/) — the core Jackson integration
- [`jackson-jspecify-spring-boot-starter`](jackson-jspecify-spring-boot-starter/) — zero-configuration Spring Boot autoconfiguration

## License

Apache License 2.0, see [LICENSE](LICENSE).
