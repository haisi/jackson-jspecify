package li.selman.jackson.jspecify.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import li.selman.jackson.jspecify.spring.support.CreateUserRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(classes = li.selman.jackson.jspecify.spring.support.TestApplication.class)
class JacksonJSpecifyAutoConfigurationTest {

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void moduleIsRegisteredOnTheAutoConfiguredMapper() {
        assertThatThrownBy(() -> jsonMapper.readValue("{}", CreateUserRequest.class))
                .isInstanceOf(MismatchedInputException.class);
    }

    @Test
    void validPayloadStillDeserializes() {
        CreateUserRequest request =
                jsonMapper.readValue("{\"username\":\"ada\",\"email\":\"a@b.com\"}", CreateUserRequest.class);
        assertThat(request.username()).isEqualTo("ada");
    }
}
