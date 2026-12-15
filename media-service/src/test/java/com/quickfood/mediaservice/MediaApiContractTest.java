package com.quickfood.mediaservice;

import com.quickfood.mediaservice.exception.GlobalExceptionHandler;
import com.quickfood.mediaservice.controller.MediaController;
import com.quickfood.mediaservice.service.MediaService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MediaApiContractTest {
    @Test
    void uploadImage_missingFile_shouldReturnFieldError() throws Exception {
        MediaService service = mock(MediaService.class);
        MockMvcBuilders.standaloneSetup(new MediaController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build()
                .perform(multipart("/api/media/upload").accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("file"))
                .andExpect(jsonPath("$.errors[0].code").value("REQUIRED"));
        verifyNoInteractions(service);
    }
}
