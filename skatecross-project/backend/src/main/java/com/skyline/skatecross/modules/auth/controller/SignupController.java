package com.skyline.skatecross.modules.auth.controller;

import com.skyline.skatecross.modules.role.repository.RoleRepository;
import com.skyline.skatecross.modules.user.entity.User;
import com.skyline.skatecross.modules.user.repository.UserRepository;
import java.util.Locale;
import javax.validation.Valid;
import javax.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class SignupController {

    public static class Request {

        @NotBlank
        @Size(max = 160)
        public String fullName;

        @NotBlank
        @Email
        @Size(max = 254)
        public String email;

        @NotBlank
        @Size(min = 12, max = 72)
        public String password;
    }

    private final com.skyline.skatecross.modules.auth.service.SignupService service;

    public SignupController(com.skyline.skatecross.modules.auth.service.SignupService service) {
        this.service = service;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public void signup(@Valid @RequestBody Request r) {
        service.signup(r.fullName, r.email, r.password);
    }
}
