package com.quickfood.authservice;

import com.quickfood.authservice.dto.common.ApiProblem.FieldError;
import com.quickfood.authservice.dto.request.RegisterRequest;
import com.quickfood.authservice.exception.BusinessException;
import com.quickfood.authservice.repository.UserRepository;
import com.quickfood.authservice.security.JwtTokenProvider;
import com.quickfood.authservice.service.AuthService;
import com.quickfood.authservice.service.OtpService;
import com.quickfood.authservice.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.*;

class AuthServiceContractTest {
    @Test
    void register_usernameAndEmailInUse_shouldReportBothFieldsWithoutCreatingAccount() {
        UserRepository users = mock(UserRepository.class);
        OtpService otp = mock(OtpService.class);
        var service = new AuthService(users, mock(PasswordEncoder.class), mock(JwtTokenProvider.class),
                mock(RefreshTokenService.class), otp);
        var request = new RegisterRequest();
        request.setUsername("customer");
        request.setEmail("customer@example.com");
        when(users.existsByUsername(request.getUsername())).thenReturn(true);
        when(users.existsByEmail(request.getEmail())).thenReturn(true);

        var error = catchThrowableOfType(() -> service.register(request), BusinessException.class);
        assertThat(error.getErrorCode().getHttpStatus().value()).isEqualTo(409);
        assertThat(error.getErrors()).extracting(FieldError::field).containsExactly("username", "email");
        verify(users, never()).save(any());
        verifyNoInteractions(otp);
    }
}
