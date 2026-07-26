package li.selman.jackson.jspecify.spring;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.MOCK;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import li.selman.jackson.jspecify.spring.support.TestApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * End-to-end proof that the starter needs zero user configuration: {@link TestApplication} does
 * not register {@link li.selman.jackson.jspecify.JSpecifyModule} itself, only depends on the
 * starter, and JSpecify nullability is enforced anyway on the request body of a real controller.
 *
 * <p>Exercises the exact matrix from the jackson-jspecify spec for {@code POST /users} with
 * {@code CreateUserRequest(String username, String email, @Nullable String nickname)}.
 */
@SpringBootTest(classes = TestApplication.class, webEnvironment = MOCK)
class JacksonJSpecifySpringBootMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void validRequestSucceeds() throws Exception {
        postUsers("{\"username\":\"ada\",\"email\":\"ada@example.com\",\"nickname\":\"a\"}")
                .andExpect(status().isOk());
    }

    @Test
    void missingUsernameFails() throws Exception {
        postUsers("{\"email\":\"ada@example.com\"}").andExpect(status().isBadRequest());
    }

    @Test
    void missingEmailFails() throws Exception {
        postUsers("{\"username\":\"ada\"}").andExpect(status().isBadRequest());
    }

    @Test
    void nullUsernameFails() throws Exception {
        postUsers("{\"username\":null,\"email\":\"ada@example.com\"}").andExpect(status().isBadRequest());
    }

    @Test
    void nullEmailFails() throws Exception {
        postUsers("{\"username\":\"ada\",\"email\":null}").andExpect(status().isBadRequest());
    }

    @Test
    void missingNicknameSucceeds() throws Exception {
        postUsers("{\"username\":\"ada\",\"email\":\"ada@example.com\"}").andExpect(status().isOk());
    }

    @Test
    void nullNicknameSucceeds() throws Exception {
        postUsers("{\"username\":\"ada\",\"email\":\"ada@example.com\",\"nickname\":null}")
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions postUsers(String json) throws Exception {
        return mockMvc.perform(
                post("/users").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
