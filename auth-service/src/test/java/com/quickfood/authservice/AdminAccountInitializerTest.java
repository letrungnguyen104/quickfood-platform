package com.quickfood.authservice;

import com.quickfood.authservice.config.AdminAccountInitializer;
import com.quickfood.authservice.entity.User;
import com.quickfood.authservice.enums.Role;
import com.quickfood.authservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminAccountInitializerTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final AdminAccountInitializer initializer = new AdminAccountInitializer(users, passwords);
    private final ApplicationArguments arguments = mock(ApplicationArguments.class);

    @Test
    void run_withoutAdmin_shouldCreateVerifiedAdminWithEncodedPassword() {
        when(users.existsByRole(Role.ROLE_ADMIN)).thenReturn(false);
        when(passwords.encode("admin")).thenReturn("encoded-admin");

        initializer.run(arguments);

        var saved = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertEquals("admin", saved.getValue().getUsername());
        assertEquals("admin@quickfood.local", saved.getValue().getEmail());
        assertEquals("encoded-admin", saved.getValue().getPassword());
        assertEquals(Role.ROLE_ADMIN, saved.getValue().getRole());
        assertTrue(saved.getValue().isVerified());
    }

    @Test
    void run_whenAdminExists_shouldNotResetOrCreateAccounts() {
        when(users.existsByRole(Role.ROLE_ADMIN)).thenReturn(true);

        initializer.run(arguments);

        verify(users, never()).save(any(User.class));
        verifyNoInteractions(passwords);
    }
}
