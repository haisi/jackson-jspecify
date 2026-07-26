package li.selman.jackson.jspecify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import li.selman.jackson.jspecify.spi.JSpecifyNullabilityInspector;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.introspect.AnnotatedClass;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.introspect.BeanPropertyDefinition;
import tools.jackson.databind.introspect.ClassIntrospector;
import tools.jackson.databind.json.JsonMapper;

class JSpecifyAnnotationIntrospectorTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final JSpecifyAnnotationIntrospector introspector =
            new JSpecifyAnnotationIntrospector(JSpecifyNullabilityInspector.INSTANCE);

    static class WithPrimitive {
        public int count;
    }

    @SuppressWarnings("NullAway.Init")
    static class WithOptional {
        public Optional<String> value;
    }

    private BeanDescription describe(Class<?> type) {
        DeserializationConfig config = mapper.deserializationConfig();
        JavaType javaType = mapper.constructType(type);
        ClassIntrospector classIntrospector = config.classIntrospectorInstance().forOperation(config);
        AnnotatedClass annotatedClass = classIntrospector.introspectClassAnnotations(javaType);
        return classIntrospector.introspectForDeserialization(javaType, annotatedClass);
    }

    private AnnotatedMember field(Class<?> type, String name) {
        BeanPropertyDefinition property = describe(type).findProperties().stream()
                .filter(p -> p.getName().equals(name))
                .findFirst()
                .orElseThrow();
        return property.getField();
    }

    @Test
    void versionIsUnknown() {
        assertThat(introspector.version().isUnknownVersion()).isTrue();
    }

    @Test
    void primitivePropertiesAreIgnoredByHasRequiredMarker() {
        AnnotatedMember count = field(WithPrimitive.class, "count");
        assertThat(introspector.hasRequiredMarker(mapper.deserializationConfig(), count))
                .isNull();
    }

    @Test
    void optionalPropertiesAreNeverRequired() {
        AnnotatedMember value = field(WithOptional.class, "value");
        assertThat(introspector.hasRequiredMarker(mapper.deserializationConfig(), value))
                .isFalse();
    }

    @Test
    void findSetterInfoIgnoresNonMemberAnnotatedTargets() {
        DeserializationConfig config = mapper.deserializationConfig();
        AnnotatedClass classLevel = config.classIntrospectorInstance()
                .forOperation(config)
                .introspectClassAnnotations(mapper.constructType(WithOptional.class));
        assertThat(introspector.findSetterInfo(config, classLevel)).isNull();
    }
}
