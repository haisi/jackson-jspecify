package li.selman.jackson.jspecify.internal;

import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.PropertyName;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.std.DelegatingDeserializer;
import tools.jackson.databind.exc.InvalidNullException;

/**
 * Wraps a bean's own deserializer to validate its properties once construction is complete.
 *
 * <p>Two independent checks run per {@link PropertyValidation}, in this order:
 *
 * <ol>
 *   <li><b>Required.</b> Jackson's native {@code hasRequiredMarker} machinery already rejects a
 *       <em>missing</em> required constructor/record parameter before construction, and
 *       {@code Nulls.FAIL} (set via {@link JSpecifyAnnotationIntrospector#findSetterInfo}) already
 *       rejects an explicit {@code null} for a required field or setter property before it is ever
 *       assigned. What neither native hook covers is a required field/setter property that is
 *       simply <em>missing</em> from the JSON: the setter is never called, and the property is
 *       silently left at its default ({@code null}). This closes that gap by re-checking, once
 *       construction finishes, that every required property still holds a non-null value.
 *   <li><b>Content.</b> For a property whose type has generic structure ({@code List}/{@code Set},
 *       {@code Map}, array, {@code Optional}), recursively validates its contents via
 *       {@link NullabilityContentValidator} — the root property value itself is not re-checked
 *       here (that is the required check's job, and it uses a different, precedence-aware
 *       "required" flag than the raw JSpecify-only decision content validation uses for nested
 *       levels).
 * </ol>
 */
final class PropertyValidatingDeserializer extends DelegatingDeserializer {

    private final List<PropertyValidation> validations;

    PropertyValidatingDeserializer(ValueDeserializer<?> delegatee, List<PropertyValidation> validations) {
        super(delegatee);
        this.validations = validations;
    }

    @Override
    protected ValueDeserializer<?> newDelegatingInstance(ValueDeserializer<?> newDelegatee) {
        return new PropertyValidatingDeserializer(newDelegatee, validations);
    }

    @Override
    public Object deserialize(JsonParser p, DeserializationContext ctxt) throws JacksonException {
        Object bean = super.deserialize(p, ctxt);
        validate(bean, ctxt);
        return bean;
    }

    @Override
    public Object deserialize(JsonParser p, DeserializationContext ctxt, Object intoValue) throws JacksonException {
        Object bean = super.deserialize(p, ctxt, intoValue);
        validate(bean, ctxt);
        return bean;
    }

    private void validate(Object bean, DeserializationContext ctxt) {
        if (bean == null) {
            return;
        }
        for (PropertyValidation validation : validations) {
            Object value = validation.property().getAccessor().getValue(bean);
            PropertyName propertyName =
                    PropertyName.construct(validation.property().getName());
            if (value == null) {
                if (validation.required()) {
                    throw InvalidNullException.from(
                            ctxt,
                            propertyName,
                            ctxt.constructType(validation.contentSpec().rawType()));
                }
                continue;
            }
            NullabilityContentValidator.validateContents(value, validation.contentSpec(), propertyName, ctxt);
        }
    }
}
