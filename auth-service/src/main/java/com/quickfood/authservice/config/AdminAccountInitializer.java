package com.quickfood.authservice.config;

import com.quickfood.authservice.entity.User;
import com.quickfood.authservice.enums.AuthProvider;
import com.quickfood.authservice.enums.Role;
import com.quickfood.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(AdminAccountInitializer.class);
    private static final String USERNAME = "admin";
    private static final String EMAIL = "admin@quickfood.local";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ROLE_ADMIN)) {
            return;
        }
        if (userRepository.existsByUsername(USERNAME) || userRepository.existsByEmail(EMAIL)) {
            throw new IllegalStateException("Cannot bootstrap admin: default username or email is already in use");
        }

        userRepository.save(User.builder()
                .username(USERNAME)
                .email(EMAIL)
                .password(passwordEncoder.encode("admin"))
                .role(Role.ROLE_ADMIN)
                .fullName("QuickFood Administrator")
                .isVerified(true)
                .status("ACTIVE")
                .provider(AuthProvider.LOCAL)
                .build());
        LOG.warn("Created development admin account. Change its password before exposing this environment.");
    }
}
