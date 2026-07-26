package li.selman.jackson.jspecify.internal;

import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.PropertyName;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.std.DelegatingDeserializer;
import tools.jackson.databind.exc.InvalidNullException;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

/**
 * Wraps a bean's own deserializer to re-check required properties once construction is complete.
 *
 * <p>Jackson's native {@code hasRequiredMarker} machinery already rejects a <em>missing</em>
 * required constructor/record parameter before construction, and {@code Nulls.FAIL} (set via
 * {@link JSpecifyAnnotationIntrospector#findSetterInfo}) already rejects an explicit {@code null}
 * for a required field or setter property before it is ever assigned. What neither native hook
 * covers is a required field/setter property that is simply <em>missing</em> from the JSON: the
 * setter is never called, and the property is silently left at its default ({@code null}). This
 * deserializer closes that gap by checking, once construction finishes, that every required
 * property Jackson's own {@link BeanPropertyDefinition#isRequired()} identifies actually holds a
 * non-null value — throwing the same {@link InvalidNullException} Jackson would have thrown had the
 * value arrived as an explicit JSON {@code null}.
 */
final class RequiredPropertyCheckingDeserializer extends DelegatingDeserializer {

    private final List<BeanPropertyDefinition> requiredProperties;

    RequiredPropertyCheckingDeserializer(
            ValueDeserializer<?> delegatee, List<BeanPropertyDefinition> requiredProperties) {
        super(delegatee);
        this.requiredProperties = requiredProperties;
    }

    @Override
    protected ValueDeserializer<?> newDelegatingInstance(ValueDeserializer<?> newDelegatee) {
        return new RequiredPropertyCheckingDeserializer(newDelegatee, requiredProperties);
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
        for (BeanPropertyDefinition property : requiredProperties) {
            Object value = property.getAccessor().getValue(bean);
            if (value == null) {
                throw InvalidNullException.from(
                        ctxt, PropertyName.construct(property.getName()), property.getPrimaryType());
            }
        }
    }
}
