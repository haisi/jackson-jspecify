package li.selman.jackson.jspecify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.InvalidNullException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Task 5's exact accept/reject matrix for collections, maps, arrays, and nested generic structures,
 * validated during deserialization.
 */
class JSpecifyModuleContentValidationTest {

    private final JsonMapper mapper =
            JsonMapper.builder().addModule(new JSpecifyModule()).build();

    record ListOfRequired(List<String> tags) {}

    record ListOfNullable(List<@Nullable String> tags) {}

    record MapOfRequiredToRequired(Map<String, Integer> counts) {}

    record MapOfRequiredToNullable(Map<String, @Nullable Integer> counts) {}

    // Array record components are otherwise flagged by Error Prone (no structural equals/hashCode);
    // intentional here since arrays are one of the container shapes this library must validate.
    @SuppressWarnings("ArrayRecordComponent")
    record ArrayOfRequired(String[] tags) {}

    @SuppressWarnings("ArrayRecordComponent")
    record ArrayOfNullable(String @Nullable [] tags) {}

    record User(String name) {}

    record DeeplyNested(Map<String, List<Set<User>>> graph) {}

    @Test
    void listOfStringRejectsNullElement() {
        assertThatThrownBy(() -> mapper.readValue("{\"tags\":[\"a\",null]}", ListOfRequired.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void listOfNullableStringAcceptsNullElement() {
        ListOfNullable result = mapper.readValue("{\"tags\":[\"a\",null]}", ListOfNullable.class);
        assertThat(result.tags()).containsExactly("a", null);
    }

    @Test
    void mapWithRequiredValueRejectsNullValue() {
        assertThatThrownBy(() -> mapper.readValue("{\"counts\":{\"a\":1,\"b\":null}}", MapOfRequiredToRequired.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void mapWithNullableValueAcceptsNullValue() {
        MapOfRequiredToNullable result = mapper.readValue("{\"counts\":{\"a\":null}}", MapOfRequiredToNullable.class);
        assertThat(result.counts()).containsEntry("a", null);
    }

    @Test
    void arrayOfStringRejectsNullElement() {
        assertThatThrownBy(() -> mapper.readValue("{\"tags\":[\"a\",null]}", ArrayOfRequired.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void nullableArrayAcceptsMissingArray() {
        ArrayOfNullable result = mapper.readValue("{}", ArrayOfNullable.class);
        assertThat(result.tags()).isNull();
    }

    @Test
    void emptyArrayHasNothingToValidateAndSucceeds() {
        ArrayOfRequired result = mapper.readValue("{\"tags\":[]}", ArrayOfRequired.class);
        assertThat(result.tags()).isEmpty();
    }

    @Test
    void deeplyNestedMapOfListOfSetRejectsNullLeaf() {
        assertThatThrownBy(() -> mapper.readValue("{\"graph\":{\"a\":[[{\"name\":\"x\"},null]]}}", DeeplyNested.class))
                .isInstanceOf(InvalidNullException.class);
    }

    @Test
    void deeplyNestedMapOfListOfSetAcceptsFullyPopulatedStructure() {
        DeeplyNested result = mapper.readValue("{\"graph\":{\"a\":[[{\"name\":\"x\"}]]}}", DeeplyNested.class);
        List<Set<User>> value = Objects.requireNonNull(result.graph().get("a"));
        assertThat(value.get(0)).extracting(User::name).containsExactly("x");
    }

    @Test
    void deeplyNestedRejectsNullInsideNestedBean() {
        assertThatThrownBy(() -> mapper.readValue("{\"graph\":{\"a\":[[{\"name\":null}]]}}", DeeplyNested.class))
                .isInstanceOf(InvalidNullException.class);
    }
}
