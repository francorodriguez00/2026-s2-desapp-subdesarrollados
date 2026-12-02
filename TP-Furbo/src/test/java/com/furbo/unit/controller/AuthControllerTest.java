package com.furbo.unit.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.adapter.dto.LoginRequestDTO;
import com.furbo.adapter.dto.RegisterRequestDTO;
import com.furbo.config.SecurityConfig;
import com.furbo.controller.AuthController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.exceptions.InvalidCredentialsException;
import com.furbo.security.JwtAuthenticationFilter;
import com.furbo.security.JwtService;
import com.furbo.service.AuthService;
import com.furbo.service.UserService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AuthController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
public class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AuthService authService;
    @MockBean private UserService userService;
    @MockBean private JwtService jwtService;
    @MockBean private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Nested
    class Register {
        @Test
        void conDatosValidos_devuelve200() throws Exception {
            RegisterRequestDTO dto = new RegisterRequestDTO();
            dto.setEmail("test@furbo.com");
            dto.setPassword("pass");
            dto.setName("Test User");

            mockMvc.perform(post("/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    class Login {
        @Test
        void conCredencialesValidas_devuelve200() throws Exception {
            LoginRequestDTO dto = new LoginRequestDTO();
            dto.setEmail("test@furbo.com");
            dto.setPassword("pass");

            when(authService.login(any())).thenReturn(new com.furbo.adapter.dto.LoginResponseDTO("token-123", "Test User", "test@furbo.com", false));

            mockMvc.perform(post("/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk());
        }

        @Test
        void conCredencialesInvalidas_devuelve401() throws Exception {
            LoginRequestDTO dto = new LoginRequestDTO();
            dto.setEmail("test@furbo.com");
            dto.setPassword("wrong");

            when(authService.login(any())).thenThrow(new InvalidCredentialsException("Invalid"));

            mockMvc.perform(post("/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    class Refresh {
        @Test
        void tokenValido_devuelve200() throws Exception {
            when(authService.refresh(any())).thenReturn(new com.furbo.adapter.dto.LoginResponseDTO("new-token", "Test User", "test@furbo.com", true));

            mockMvc.perform(post("/auth/refresh")
                    .header("Authorization", "Bearer valid-token"))
                    .andExpect(status().isOk());
        }

        @Test
        void tokenInvalido_devuelve422() throws Exception {
            when(authService.refresh(any())).thenThrow(new com.furbo.exceptions.BusinessRuleException("Token inválido o expirado"));

            mockMvc.perform(post("/auth/refresh")
                    .header("Authorization", "Bearer invalid-token"))
                    .andExpect(status().isUnprocessableEntity());
        }

        @Test
        void sinHeader_devuelve422() throws Exception {
            when(authService.refresh(any())).thenThrow(new com.furbo.exceptions.BusinessRuleException("Token no proporcionado"));

            mockMvc.perform(post("/auth/refresh"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }
}
