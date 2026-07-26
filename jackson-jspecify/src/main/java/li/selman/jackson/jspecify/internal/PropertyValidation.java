package li.selman.jackson.jspecify.internal;

import tools.jackson.databind.introspect.BeanPropertyDefinition;

/**
 * What {@link PropertyValidatingDeserializer} should check for a single property: whether it must
 * be non-null ({@code required}, already precedence-resolved by
 * {@link JSpecifyAnnotationIntrospector#hasRequiredMarker}), and/or the recursive
 * {@link NullabilitySpec} to validate its contents against if its type has generic structure.
 */
record PropertyValidation(BeanPropertyDefinition property, boolean required, NullabilitySpec contentSpec) {}
