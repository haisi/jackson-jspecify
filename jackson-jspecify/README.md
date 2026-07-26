# jackson-jspecify

The core Jackson 3 integration. See the [root README](../README.md) for the full picture; this page
is a quick reference for using the module directly (without Spring Boot).

## Install

```xml
<dependency>
  <groupId>li.selman.jackson-jspecify</groupId>
  <artifactId>jackson-jspecify</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Use

```java
JsonMapper mapper = JsonMapper.builder()
        .addModule(new JSpecifyModule())
        .build();
```

That's it — every bean type deserialized through `mapper` from then on enforces JSpecify
nullability, including nested DTOs, collections, maps, arrays, and arbitrarily nested generics.

## Package layout

```
li.selman.jackson.jspecify
├── spi/               Public SPI: NullabilityInspector + the default JSpecifyNullabilityInspector
├── internal/           Jackson integration plumbing — not part of the public API
└── JSpecifyModule      The JacksonModule you register
```

## Using a different nullability model

```java
NullabilityInspector myInspector = type -> /* your own decision */;
JsonMapper mapper = JsonMapper.builder()
        .addModule(new JSpecifyModule(myInspector))
        .build();
```

Everything else — precedence, the required/null-content checks, recursion through generics — stays
the same; only what counts as "nullable" changes.
