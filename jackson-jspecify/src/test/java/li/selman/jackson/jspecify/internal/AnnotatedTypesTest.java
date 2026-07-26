package li.selman.jackson.jspecify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Member;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.introspect.Annotated;
import tools.jackson.databind.introspect.AnnotatedClass;
import tools.jackson.databind.introspect.AnnotatedField;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.introspect.AnnotatedMethod;
import tools.jackson.databind.introspect.AnnotatedParameter;
import tools.jackson.databind.introspect.AnnotationMap;
import tools.jackson.databind.introspect.BeanPropertyDefinition;
import tools.jackson.databind.introspect.ClassIntrospector;
import tools.jackson.databind.introspect.TypeResolutionContext;
import tools.jackson.databind.json.JsonMapper;

class AnnotatedTypesTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @SuppressWarnings("NullAway.Init")
    static class WithField {
        public String value;
    }

    @SuppressWarnings("NullAway.Init")
    static class WithGetterSetter {
        private String value;

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    record WithConstructorParam(String value) {}

    @SuppressWarnings("NullAway.Init")
    static class GenericHolder<T> {
        T value;
    }

    private BeanDescription describe(Class<?> type) {
        DeserializationConfig config = mapper.deserializationConfig();
        JavaType javaType = mapper.constructType(type);
        ClassIntrospector introspector = config.classIntrospectorInstance().forOperation(config);
        AnnotatedClass annotatedClass = introspector.introspectClassAnnotations(javaType);
        return introspector.introspectForDeserialization(javaType, annotatedClass);
    }

    private BeanPropertyDefinition property(Class<?> type, String name) {
        return describe(type).findProperties().stream()
                .filter(p -> p.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void resolvesRootTypeFromAField() {
        AnnotatedField field = property(WithField.class, "value").getField();
        AnnotatedType type = AnnotatedTypes.rootTypeOf(field);
        assertThat(AnnotatedTypes.rawClassOf(type)).isEqualTo(String.class);
    }

    @Test
    void resolvesRootTypeFromAGetter() {
        AnnotatedMethod getter = property(WithGetterSetter.class, "value").getGetter();
        AnnotatedType type = AnnotatedTypes.rootTypeOf(getter);
        assertThat(AnnotatedTypes.rawClassOf(type)).isEqualTo(String.class);
    }

    @Test
    void resolvesRootTypeFromASetter() {
        AnnotatedMethod setter = property(WithGetterSetter.class, "value").getSetter();
        AnnotatedType type = AnnotatedTypes.rootTypeOf(setter);
        assertThat(AnnotatedTypes.rawClassOf(type)).isEqualTo(String.class);
    }

    @Test
    void resolvesRootTypeFromAConstructorParameter() {
        AnnotatedParameter parameter =
                property(WithConstructorParam.class, "value").getConstructorParameter();
        AnnotatedType type = AnnotatedTypes.rootTypeOf(parameter);
        assertThat(AnnotatedTypes.rawClassOf(type)).isEqualTo(String.class);
    }

    /**
     * A fourth {@link AnnotatedMember} subtype Jackson itself never constructs, purely to exercise
     * {@link AnnotatedTypes#rootTypeOf}'s defensive fallback. None of the unimplemented methods are
     * ever called by {@code rootTypeOf} (which only does {@code instanceof} checks before throwing),
     * so they just throw if that assumption ever stops holding.
     */
    private static final class NeitherFieldMethodNorParameter extends AnnotatedMember {
        NeitherFieldMethodNorParameter() {
            super(
                    (TypeResolutionContext) type -> {
                        throw new UnsupportedOperationException();
                    },
                    new AnnotationMap());
        }

        @Override
        public Annotated withAnnotations(AnnotationMap fallback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Class<?> getDeclaringClass() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Member getMember() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setValue(Object pojo, Object value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object getValue(Object pojo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.lang.reflect.AnnotatedElement getAnnotated() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected int getModifiers() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getName() {
            throw new UnsupportedOperationException();
        }

        @Override
        public JavaType getType() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Class<?> getRawType() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean equals(Object other) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int hashCode() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String toString() {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    void rejectsAnUnsupportedMemberKind() {
        assertThatThrownBy(() -> AnnotatedTypes.rootTypeOf(new NeitherFieldMethodNorParameter()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported annotated member type");
    }

    @Test
    void rawClassOfFallsBackToObjectForAnUnresolvedTypeVariable() throws NoSuchFieldException {
        // GenericHolder<T>'s own field declares type `T`: reflectively, that's a TypeVariable, not
        // a Class or ParameterizedType, even though any concrete *use* of GenericHolder resolves T
        // to something real - the field's own AnnotatedType still reports the unresolved variable.
        AnnotatedType type = GenericHolder.class.getDeclaredField("value").getAnnotatedType();
        assertThat(AnnotatedTypes.rawClassOf(type)).isEqualTo(Object.class);
    }
}
