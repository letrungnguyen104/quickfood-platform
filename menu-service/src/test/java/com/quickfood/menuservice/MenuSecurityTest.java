package com.quickfood.menuservice;

import com.quickfood.menuservice.controller.MenuController;
import com.quickfood.menuservice.security.JwtAuthenticationFilter;
import com.quickfood.menuservice.security.JwtTokenProvider;
import com.quickfood.menuservice.security.SecurityConfig;
import com.quickfood.menuservice.service.CategoryService;
import com.quickfood.menuservice.service.MenuItemService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MenuController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class MenuSecurityTest {
    @Autowired
    private MockMvc mvc;
    @MockBean
    private CategoryService categoryService;
    @MockBean
    private MenuItemService menuItemService;
    @MockBean
    private JwtTokenProvider tokenProvider;

    @Test
    void menuMutation_withoutToken_shouldBeUnauthorized() throws Exception {
        mvc.perform(post("/api/menus/categories"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(categoryService, menuItemService);
    }

    @Test
    void menuMutation_withCustomerToken_shouldBeForbidden() throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("customer");
        when(claims.get("role", String.class)).thenReturn("ROLE_CUSTOMER");
        when(tokenProvider.parseToken("customer")).thenReturn(claims);

        mvc.perform(post("/api/menus/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer customer"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(categoryService, menuItemService);
    }
}
