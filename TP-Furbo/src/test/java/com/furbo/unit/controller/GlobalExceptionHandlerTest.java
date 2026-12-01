package com.furbo.unit.controller;

import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.exceptions.BusinessRuleException;
import com.furbo.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    static class DummyController {
        @GetMapping("/test-not-found")
        public void notFound() { throw new NotFoundException("No encontrado"); }

        @GetMapping("/test-business")
        public void business() { throw new BusinessRuleException("Error de negocio"); }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void handleNotFound_returns404() throws Exception {
        mockMvc.perform(get("/test-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No encontrado"));
    }

    @Test
    void handleBusinessRule_returns422() throws Exception {
        mockMvc.perform(get("/test-business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Error de negocio"));
    }
}
