package com.skyline.skatecross.common.config;

import com.skyline.skatecross.modules.role.repository.RoleRepository;
import com.skyline.skatecross.modules.user.entity.User;
import com.skyline.skatecross.modules.user.repository.UserRepository;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final String email, password;

    public AdminBootstrap(
        UserRepository users,
        RoleRepository roles,
        PasswordEncoder passwords,
        @Value("${app.bootstrap.email:}") String email,
        @Value("${app.bootstrap.password:}") String password
    ) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (email.trim().isEmpty() || password.isEmpty()) return;
        if (
            password.length() < 12 ||
            password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
        ) throw new IllegalStateException(
            "Bootstrap password harus minimal 12 karakter dan maksimal 72 byte"
        );
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(normalized)) return;
        User u = new User();
        u.setFullName("Administrator");
        u.setEmail(normalized);
        u.setPasswordHash(passwords.encode(password));
        u.setRole(
            roles
                .findByCode("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException("Role SUPER_ADMIN belum tersedia"))
        );
        users.save(u);
    }
}
