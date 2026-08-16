package com.eaglebank.auth;

import com.eaglebank.auth.api.LoginRequest;
import com.eaglebank.auth.api.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        var token = authenticationService.authenticate(request.email(), request.password());

        return new LoginResponse(token);
    }
}
