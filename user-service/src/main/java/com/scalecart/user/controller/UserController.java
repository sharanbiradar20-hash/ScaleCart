package com.scalecart.user.controller;

import com.scalecart.common.security.SecurityUtils;
import com.scalecart.user.dto.AuthDtos.UserResponse;
import com.scalecart.user.service.AuthService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final AuthService s;
    public UserController(AuthService s) {
        this.s = s;
    }
    @GetMapping("/me") public UserResponse me() {
        return s.me(SecurityUtils.currentUser().userId());
    }
    @GetMapping @PreAuthorize("hasRole('ADMIN')") public List<UserResponse> list() {
        return s.listUsers();
    }
}
