package com.quickfood.authservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickfood.authservice.dto.common.ApiProblem;
import com.quickfood.authservice.exception.ErrorCode;
import com.quickfood.authservice.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(handling -> handling
                    .authenticationEntryPoint((request, response, exception) -> {
                        ErrorCode code = (ErrorCode) request.getAttribute(JwtAuthenticationFilter.TOKEN_ERROR);
                        response.setHeader(HttpHeaders.WWW_AUTHENTICATE,
                                code == null ? "Bearer" : "Bearer error=\"invalid_token\"");
                        writeError(request, response, code == null ? ErrorCode.UNAUTHENTICATED : code);
                    })
                    .accessDeniedHandler((request, response, exception) ->
                            writeError(request, response, ErrorCode.ACCESS_DENIED)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/auth/register", 
                    "/api/auth/login", 
                    "/api/auth/refresh", 
                    "/api/auth/verify-otp", 
                    "/api/auth/resend-otp",
                    "/api/auth/google",
                    "/api/auth/forgot-password", 
                    "/api/auth/reset-password"
                ).permitAll()
                .requestMatchers(HttpMethod.PUT, "/api/auth/upgrade-vendor/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
            
        return http.build();
    }

    private void writeError(HttpServletRequest request, HttpServletResponse response, ErrorCode code)
            throws IOException {
        var trace = (RequestTrace) request.getAttribute(RequestTrace.ATTRIBUTE);
        var problem = ApiProblem.of(code.getHttpStatus(), code.getCode(), code.getMessage(),
                trace == null ? null : trace.traceId(), List.of());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setStatus(problem.status());
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
