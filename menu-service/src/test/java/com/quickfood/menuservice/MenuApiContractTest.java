package com.quickfood.menuservice;

import com.quickfood.menuservice.exception.GlobalExceptionHandler;
import com.quickfood.menuservice.controller.MenuController;
import com.quickfood.menuservice.service.CategoryService;
import com.quickfood.menuservice.service.MenuItemService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MenuApiContractTest {
    @Test
    void createResource_invalidFields_shouldReturnEachViolation() throws Exception {
        MockMvcBuilders.standaloneSetup(new MenuController(mock(CategoryService.class), mock(MenuItemService.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(post("/api/menus/categories").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItems("restaurantId", "name")));
    }
}
