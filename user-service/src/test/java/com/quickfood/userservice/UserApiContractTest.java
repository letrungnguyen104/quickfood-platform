package com.quickfood.userservice;

import com.quickfood.userservice.exception.GlobalExceptionHandler;
import com.quickfood.userservice.controller.UserProfileController;
import com.quickfood.userservice.service.UserProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserApiContractTest {
    @Test
    void createResource_invalidFields_shouldReturnEachViolation() throws Exception {
        MockMvcBuilders.standaloneSetup(new UserProfileController(mock(UserProfileService.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(post("/api/users/example@example.com/addresses").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItems("receiverName", "receiverPhone", "streetAddress")));
    }
}
