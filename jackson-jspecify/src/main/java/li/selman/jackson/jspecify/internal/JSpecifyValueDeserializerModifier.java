package li.selman.jackson.jspecify.internal;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.ValueDeserializerModifier;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

/**
 * Wraps every bean deserializer that has at least one required property in a
 * {@link RequiredPropertyCheckingDeserializer}, so a required field/setter property that is simply
 * absent from the JSON fails the same way an explicit {@code null} would.
 *
 * <p>The required-property list is computed once here, at deserializer-construction time, from
 * {@link BeanPropertyDefinition#isRequired()} — which already reflects the fully precedence-resolved
 * answer from {@link JSpecifyAnnotationIntrospector#hasRequiredMarker}, so this class makes no
 * nullability decisions of its own. Because Jackson caches deserializers per type, this computation
 * runs once per bean class rather than once per deserialized instance.
 */
public final class JSpecifyValueDeserializerModifier extends ValueDeserializerModifier {

    @Override
    public ValueDeserializer<?> modifyDeserializer(
            DeserializationConfig config,
            BeanDescription.Supplier beanDescSupplier,
            ValueDeserializer<?> deserializer) {
        List<BeanPropertyDefinition> required = requiredProperties(beanDescSupplier.get());
        if (required.isEmpty()) {
            return deserializer;
        }
        return new RequiredPropertyCheckingDeserializer(deserializer, required);
    }

    private static List<BeanPropertyDefinition> requiredProperties(BeanDescription beanDescription) {
        List<BeanPropertyDefinition> required = new ArrayList<>();
        for (BeanPropertyDefinition property : beanDescription.findProperties()) {
            if (!property.isRequired() || property.getAccessor() == null) {
                continue;
            }
            // Jackson only unlocks (setAccessible) members it plans to invoke itself, which for a
            // deserialization-only pipeline is setters/fields/constructors, not getters. This class
            // reads the accessor back out after construction, so it must unlock it explicitly.
            property.getAccessor().fixAccess(true);
            required.add(property);
        }
        return List.copyOf(required);
    }
}
