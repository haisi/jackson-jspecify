You are implementing a production-quality open source library.

# Project

Name:

    jackson-jspecify

Goal:

Provide runtime enforcement of JSpecify nullability for Jackson 3.

After a successful deserialization, the resulting object graph must satisfy the same nullability contract assumed by compile-time tools such as NullAway.

The goal is to eliminate duplicate annotations like

    @NotNull

or

    @JsonProperty(required = true)

throughout DTOs.

Instead, JSpecify becomes the single source of truth.

Only Jackson 3 should be supported.

Use:

- Java 21
- Maven
- JSpecify
- Jackson 3
- Spring Boot (Jackson 3 compatible)
- JUnit 5

Do not support Jackson 2.

---

# High-level behavior

Reference types are NON-NULL by default.

A reference becomes nullable only if explicitly annotated with

    @org.jspecify.annotations.Nullable

Examples

    String username

required

    @Nullable String username

optional

    List<String>

required list
non-null elements

    List<@Nullable String>

required list
nullable elements

    @Nullable List<String>

nullable list
non-null elements

    @Nullable List<@Nullable String>

nullable list
nullable elements

The runtime behavior should exactly match these semantics.

---

# Architecture

Create two Maven modules.

Module 1

    jackson-jspecify

Contains

- Jackson integration
- AnnotationIntrospector
- Module
- Nullability inspection
- Runtime validation

Module 2

    jackson-jspecify-spring-boot-starter

Contains

- AutoConfiguration
- ObjectMapper registration
- zero user configuration

The starter should work simply by adding the dependency.

---

# Design principles

Use Jackson extension points.

Do NOT replace Jackson deserialization.

Do NOT fork Jackson.

Prefer

- AnnotationIntrospector
- Module
- BeanDeserializerModifier
- TypeModifier
- other official extension points

The library should feel like a natural Jackson module.

---

# Internal SPI

Do NOT hardcode JSpecify throughout the codebase.

Instead define a small SPI.

Example

NullabilityInspector

responsible for

- property nullability
- type-use nullability

Provide

JSpecifyNullabilityInspector

as the default implementation.

This makes future support for

- Jakarta annotations
- Checker Framework
- JetBrains annotations

possible without changing the Jackson integration.

---

# Required precedence

When determining whether something is required:

1. Explicit Jackson configuration
2. JSpecify annotations
3. Default non-null

Jackson annotations always win.

---

# Special cases

Primitive fields

Ignore.

Optional<T>

Never required.

Missing Optional

becomes

Optional.empty()

Collections

Support

- List
- Set
- Map
- arrays

---

# Runtime guarantees

If deserialization succeeds,

every reachable object

must satisfy the declared JSpecify nullability contract.

Otherwise deserialization must fail using standard Jackson exceptions.

---

#################################################################
#
# TASK 1
#
#################################################################

Design the project architecture.

Create

- package layout
- module layout
- SPI
- extension points
- README

No implementation yet.

Stop.

Wait.

---

#################################################################
#
# TASK 2
#
#################################################################

Implement property-level nullability.

Support

- fields
- getters
- setters
- constructor parameters
- record components

Implement

AnnotationIntrospector

or the most appropriate Jackson 3 extension point.

Required behavior

Missing required property

-> fail

Null required property

-> fail

Nullable property

-> succeed

Implement unit tests.

Stop.

Wait.

---

#################################################################
#
# TASK 3
#
#################################################################

Implement Spring Boot starter.

Register automatically.

No user configuration.

Create MVC integration tests.

Example controller

POST /users

Request

record CreateUserRequest(

    String username,

    String email,

    @Nullable String nickname

)

Controller

@PostMapping("/users")

ResponseEntity<CreateUserRequest>

Verify

Valid request

200

Missing username

400

Missing email

400

Null username

400

Null email

400

Missing nickname

200

Null nickname

200

Stop.

Wait.

---

#################################################################
#
# TASK 4
#
#################################################################

Implement type-use nullability.

Support

List<String>

List<@Nullable String>

Map<String,Integer>

Map<@Nullable String,Integer>

Map<String,@Nullable Integer>

Nested generics

Example

Map<String,List<Set<User>>>

Use the AnnotatedType API.

Recursively inspect type arguments.

Do not duplicate validation logic.

Reuse the SPI.

Stop.

Wait.

---

#################################################################
#
# TASK 5
#
#################################################################

Integrate type-use validation into Jackson.

Validate

collections

maps

arrays

nested generic structures

Validation must happen during deserialization.

Examples

List<String>

reject

[ null ]

List<@Nullable String>

accept

[ null ]

Map<String,Integer>

reject

{ null : 1 }

Map<String,@Nullable Integer>

accept

{ "a": null }

Map<String,List<String>>

reject

{ "a": [ null ] }

Nested validation must recurse indefinitely.

Stop.

Wait.

---

#################################################################
#
# TASK 6
#
#################################################################

Implement extensive tests.

Include

records

JavaBeans

inheritance

nested DTOs

collections

maps

arrays

nested generics

Optional

@JsonProperty(required=true)

@JsonProperty(required=false)

Ensure precedence rules hold.

---

#################################################################
#
# TASK 7
#
#################################################################

Improve developer experience.

Add

README

examples

Javadocs

Maven publishing metadata

GitHub Actions

code formatting

OSS license

release documentation

native-image notes

performance notes

benchmarks

See my https://github.com/haisi/null-markeder library for all the open-source goodies.

---

# Quality requirements

Favor immutable design.

Avoid reflection where Jackson already exposes metadata.

Cache expensive nullability lookups.

Document every public API.

Every feature must have tests.

The code should be suitable for publishing as a popular OSS library.