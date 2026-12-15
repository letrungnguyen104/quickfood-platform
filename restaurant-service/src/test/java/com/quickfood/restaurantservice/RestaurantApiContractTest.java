package com.quickfood.restaurantservice;

import com.quickfood.restaurantservice.exception.GlobalExceptionHandler;
import com.quickfood.restaurantservice.controller.RestaurantController;
import com.quickfood.restaurantservice.service.RestaurantService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RestaurantApiContractTest {
    private final RestaurantService service = mock(RestaurantService.class);
    private final org.springframework.test.web.servlet.MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new RestaurantController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void createRestaurant_invalidPayload_shouldReportEachField() throws Exception {
        mvc.perform(post("/api/restaurants")
                        .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"\",\"ownerEmail\":\"invalid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItems("name", "ownerEmail", "address")));
        verifyNoInteractions(service);
    }

    @Test
    void restaurantRoute_unsupportedMethod_shouldPreserveAllowHeader() throws Exception {
        mvc.perform(patch("/api/restaurants").accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")))
                .andExpect(jsonPath("$.code").value("SYS_405"));
    }
}
