package com.quickfood.authservice;

import com.quickfood.authservice.config.RequestTraceConfiguration;
import com.quickfood.authservice.config.SecurityConfig;
import com.quickfood.authservice.controller.AuthController;
import com.quickfood.authservice.security.JwtAuthenticationFilter;
import com.quickfood.authservice.security.JwtTokenProvider;
import com.quickfood.authservice.service.AuthService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RequestTraceConfiguration.class})
class AuthApiContractTest {
    @Autowired
    private MockMvc mvc;
    @MockBean
    private AuthService authService;
    @MockBean
    private JwtTokenProvider tokens;

    @Test
    void getMe_withoutToken_shouldReturnNegotiatedAuthenticationError() throws Exception {
        mvc.perform(get("/api/auth/me").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("AUTH_005"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.traceId").isString());
    }

    @Test
    void getMe_expiredToken_shouldIdentifyRefreshableError() throws Exception {
        when(tokens.parseToken("expired")).thenThrow(new ExpiredJwtException(null, null, "expired"));
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer expired")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_006"));
    }

    @Test
    void upgradeVendor_customerToken_shouldBeForbidden() throws Exception {
        Claims claims = mock(Claims.class);
        when(tokens.parseToken("customer")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("customer");
        when(claims.get("role", String.class)).thenReturn("ROLE_CUSTOMER");

        mvc.perform(put("/api/auth/upgrade-vendor/vendor@example.com")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer customer")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_010"));
        verifyNoInteractions(authService);
    }

    @Test
    void register_multipleConstraints_shouldReturnAllMessagesPerField() throws Exception {
        mvc.perform(post("/api/auth/register").accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\",\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'username')].code", hasItems("NOT_BLANK", "SIZE")))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].code", hasItems("NOT_BLANK", "SIZE")))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].code", hasItems("EMAIL")));
    }
}
