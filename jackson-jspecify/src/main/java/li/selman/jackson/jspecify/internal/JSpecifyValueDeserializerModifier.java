package li.selman.jackson.jspecify.internal;

import java.lang.reflect.AnnotatedType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import li.selman.jackson.jspecify.internal.NullabilitySpec.Shape;
import li.selman.jackson.jspecify.spi.NullabilityInspector;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.ValueDeserializerModifier;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

/**
 * Wraps every bean deserializer that has at least one property needing validation in a
 * {@link PropertyValidatingDeserializer}: a required property (so a required field/setter property
 * that is simply absent from the JSON fails the same way an explicit {@code null} would — see
 * {@link PropertyValidatingDeserializer}), and/or a property whose type has generic structure
 * ({@code List}/{@code Set}, {@code Map}, array, {@code Optional}) needing its contents recursively
 * checked.
 *
 * <p>Both the required flag and the {@link NullabilitySpec} are computed once here, at
 * deserializer-construction time, from {@link BeanPropertyDefinition#isRequired()} (which already
 * reflects the fully precedence-resolved answer from
 * {@link JSpecifyAnnotationIntrospector#hasRequiredMarker}) and {@link NullabilitySpecFactory}
 * respectively — this class makes no nullability decisions of its own. Because Jackson caches
 * deserializers per type, this computation runs once per bean class rather than once per
 * deserialized instance.
 */
public final class JSpecifyValueDeserializerModifier extends ValueDeserializerModifier {

    private final NullabilityInspector inspector;

    public JSpecifyValueDeserializerModifier(NullabilityInspector inspector) {
        this.inspector = Objects.requireNonNull(inspector, "inspector");
    }

    @Override
    public ValueDeserializer<?> modifyDeserializer(
            DeserializationConfig config,
            BeanDescription.Supplier beanDescSupplier,
            ValueDeserializer<?> deserializer) {
        List<PropertyValidation> validations = buildValidations(beanDescSupplier.get());
        if (validations.isEmpty()) {
            return deserializer;
        }
        return new PropertyValidatingDeserializer(deserializer, validations);
    }

    private List<PropertyValidation> buildValidations(BeanDescription beanDescription) {
        NullabilitySpecFactory specFactory = new NullabilitySpecFactory(inspector);
        List<PropertyValidation> validations = new ArrayList<>();
        for (BeanPropertyDefinition property : beanDescription.findProperties()) {
            if (property.getAccessor() == null) {
                continue;
            }
            boolean required = property.isRequired();

            AnnotatedType type = AnnotatedTypes.rootTypeOf(property.getAccessor());
            NullabilitySpec contentSpec = specFactory.create(type);

            if (!required && contentSpec.shape() == Shape.SCALAR) {
                continue;
            }
            // Jackson only unlocks (setAccessible) members it plans to invoke itself, which for a
            // deserialization-only pipeline is setters/fields/constructors, not getters. This class
            // reads the accessor back out after construction, so it must unlock it explicitly.
            property.getAccessor().fixAccess(true);
            validations.add(new PropertyValidation(property, required, contentSpec));
        }
        return List.copyOf(validations);
    }
}
