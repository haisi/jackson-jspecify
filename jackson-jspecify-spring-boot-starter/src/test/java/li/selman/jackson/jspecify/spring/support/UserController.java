package li.selman.jackson.jspecify.spring.support;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    @PostMapping("/users")
    public ResponseEntity<CreateUserRequest> createUser(@RequestBody CreateUserRequest request) {
        return ResponseEntity.ok(request);
    }
}
