package com.scalecart.user.controller;

import com.scalecart.user.dto.AuthDtos.*;
import com.scalecart.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService s;
    public AuthController(AuthService s) {
        this.s = s;
    }
    @PostMapping("/signup") @ResponseStatus(HttpStatus.CREATED) public AuthResponse signup(@Valid @RequestBody SignupRequest r) {
        return s.signup(r);
    }
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest r) {
        return s.login(r);
    }
}
