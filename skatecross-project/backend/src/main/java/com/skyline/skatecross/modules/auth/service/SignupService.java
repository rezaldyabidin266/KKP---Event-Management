package com.skyline.skatecross.modules.auth.service;

import com.skyline.skatecross.modules.role.repository.RoleRepository;
import com.skyline.skatecross.modules.user.entity.User;
import com.skyline.skatecross.modules.user.repository.UserRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SignupService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;

    public SignupService(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
    }

    @Transactional
    public void signup(String fullName, String rawEmail, String password) {
        if (
            password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
        ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password maksimal 72 byte");
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Email sudah digunakan"
        );
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(password));
        user.setRole(
            roles
                .findByCode("PARTICIPANT")
                .filter(r -> r.isActive())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Role peserta belum tersedia"
                    )
                )
        );
        users.save(user);
    }
}
