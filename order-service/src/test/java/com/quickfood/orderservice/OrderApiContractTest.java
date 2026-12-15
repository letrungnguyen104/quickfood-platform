package com.quickfood.orderservice;

import com.quickfood.orderservice.exception.GlobalExceptionHandler;
import com.quickfood.orderservice.controller.OrderController;
import com.quickfood.orderservice.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderApiContractTest {
    private final OrderService service = mock(OrderService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createOrder_multipleInvalidFields_shouldReturnAllErrors() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
                        .content("""
                                {
                                  "customerEmail": "invalid",
                                  "restaurantId": 0,
                                  "customerPhone": "",
                                  "items": [{"quantity": 0}, {"menuItemId": 11}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("SYS_400"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("customerEmail", "restaurantId", "customerPhone",
                        "deliveryAddress", "items[0].menuItemId", "items[0].quantity", "items[1].quantity")))
                .andExpect(jsonPath("$.errors[?(@.field == 'items[0].quantity')].code", hasItems("POSITIVE")));
        verifyNoInteractions(service);
    }

    @Test
    void createOrder_jsonAccept_shouldStillReceiveProblemDetails() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:quickfood:problem:sys-400"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("customerEmail")))
                .andExpect(jsonPath("$.success").doesNotExist());
        verifyNoInteractions(service);
    }

    @Test
    void createOrder_invalidNestedType_shouldIdentifyField() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content("{\"items\":[{\"quantity\":\"wrong\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[0].quantity"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_TYPE"));
        verifyNoInteractions(service);
    }
}
