package com.eaglebank.user;

import com.eaglebank.user.api.CreateUserRequest;
import com.eaglebank.user.api.UpdateUserRequest;
import com.eaglebank.user.api.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        var user = userService.create(request);

        return UserResponse.from(user);
    }

    @GetMapping("/{userId}")
    public UserResponse get(@PathVariable String userId, Authentication authentication) {

        return UserResponse.from(userService.get(authentication.getName(), userId));
    }

    @PatchMapping("/{userId}")
    public UserResponse update(
            @PathVariable String userId, @Valid @RequestBody UpdateUserRequest request, Authentication authentication) {

        return UserResponse.from(userService.update(authentication.getName(), userId, request));
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String userId, Authentication authentication) {

        userService.delete(authentication.getName(), userId);
    }
}
