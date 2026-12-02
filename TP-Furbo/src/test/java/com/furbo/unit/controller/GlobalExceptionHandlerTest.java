package com.furbo.unit.controller;

import com.furbo.adapter.dto.ErrorResponseDTO;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.exceptions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.NoSuchElementException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private GlobalExceptionHandler exceptionHandler;

    @RestController
    static class DummyController {
        @GetMapping("/test-not-found")
        public void notFound() { throw new NotFoundException("No encontrado"); }

        @GetMapping("/test-business")
        public void business() { throw new BusinessRuleException("Error de negocio"); }
    }

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyController())
                .setControllerAdvice(exceptionHandler)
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

    @Test
    void handleConflict() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handleConflict(new ConflictException("Conflicto"));
        assertEquals(409, res.getStatusCode().value());
        assertEquals("Conflicto", res.getBody().message());
    }

    @Test
    void handleInvalidCredentials() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handleInvalidCredentials(new InvalidCredentialsException("Credenciales inválidas"));
        assertEquals(401, res.getStatusCode().value());
        assertEquals("Credenciales inválidas", res.getBody().message());
    }

    @Test
    void handleDataIntegrityViolation() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handleDataIntegrityViolation(new DataIntegrityViolationException("Duplicado"));
        assertEquals(409, res.getStatusCode().value());
    }

    @Test
    void handleInvalidFilter() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handle(new InvalidFilterException("Filtro inválido"));
        assertEquals(400, res.getStatusCode().value());
        assertEquals("Filtro inválido", res.getBody().message());
    }

    @Test
    void handleIllegalArgument() {
        ResponseEntity<ErrorResponseDTO> res1 = exceptionHandler.handle(new IllegalArgumentException("Arg inválido"));
        assertEquals(400, res1.getStatusCode().value());
        assertEquals("Arg inválido", res1.getBody().message());

        ResponseEntity<ErrorResponseDTO> res2 = exceptionHandler.handle(new IllegalArgumentException((String) null));
        assertEquals(400, res2.getStatusCode().value());
        assertEquals("Bad request", res2.getBody().message());
    }

    @Test
    void handleIllegalState() {
        ResponseEntity<ErrorResponseDTO> res1 = exceptionHandler.handle(new IllegalStateException("Estado inválido"));
        assertEquals(422, res1.getStatusCode().value());
        assertEquals("Estado inválido", res1.getBody().message());

        ResponseEntity<ErrorResponseDTO> res2 = exceptionHandler.handle(new IllegalStateException((String) null));
        assertEquals(422, res2.getStatusCode().value());
        assertEquals("Unprocessable entity", res2.getBody().message());
    }

    @Test
    void handleNoSuchElement() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handle(new NoSuchElementException("No elemento"));
        assertEquals(404, res.getStatusCode().value());
    }

    @Test
    void handleValidation() {
        BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new FieldError("target", "email", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handleValidation(ex);
        assertEquals(400, res.getStatusCode().value());
        assertEquals("Error de validación", res.getBody().message());
        assertTrue(res.getBody().details().contains("email: must not be blank"));
    }

    @Test
    void handleGeneric() {
        ResponseEntity<ErrorResponseDTO> res = exceptionHandler.handleGeneric(new RuntimeException("Error genérico"));
        assertEquals(500, res.getStatusCode().value());
    }
}
