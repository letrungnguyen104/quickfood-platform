package com.quickfood.restaurantservice;

import com.quickfood.restaurantservice.controller.RestaurantController;
import com.quickfood.restaurantservice.security.JwtAuthenticationFilter;
import com.quickfood.restaurantservice.security.JwtTokenProvider;
import com.quickfood.restaurantservice.security.SecurityConfig;
import com.quickfood.restaurantservice.service.RestaurantService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RestaurantController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class RestaurantSecurityTest {
    @Autowired
    private MockMvc mvc;
    @MockBean
    private RestaurantService restaurantService;
    @MockBean
    private JwtTokenProvider tokenProvider;

    @Test
    void adminRestaurantList_withoutToken_shouldBeUnauthorized() throws Exception {
        mvc.perform(get("/api/restaurants/admin"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(restaurantService);
    }

    @Test
    void restaurantUpdate_withCustomerToken_shouldBeForbidden() throws Exception {
        Claims claims = claimsFor("ROLE_CUSTOMER");
        when(tokenProvider.parseToken("customer")).thenReturn(claims);

        mvc.perform(put("/api/restaurants/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer customer"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(restaurantService);
    }

    private Claims claimsFor(String role) {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("customer");
        when(claims.get("role", String.class)).thenReturn(role);
        return claims;
    }
}
