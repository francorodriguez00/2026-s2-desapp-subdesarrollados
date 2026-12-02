package com.furbo.unit.service;

import com.furbo.adapter.dto.LoginRequestDTO;
import com.furbo.adapter.dto.RegisterRequestDTO;
import com.furbo.exceptions.InvalidCredentialsException;
import com.furbo.model.User;
import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.UserRepository;
import com.furbo.security.JwtService;
import com.furbo.security.PasswordHasher;
import com.furbo.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private PortfolioRepository portfolioRepository;

    @InjectMocks
    private AuthService authService;

    private LoginRequestDTO loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        loginRequest = new LoginRequestDTO();
        loginRequest.setEmail("test@furbo.com");
        loginRequest.setPassword("correctPassword");

        user = new User();
        user.setEmail("test@furbo.com");
        user.setPassword("hashedPassword");
        user.setName("Test User");
        user.setIsSuperuser(true);
    }

    @Test
    void shouldRegisterUserSuccessfully() {
        RegisterRequestDTO registerRequest = new RegisterRequestDTO();
        registerRequest.setEmail("newuser@furbo.com");
        registerRequest.setPassword("rawPassword");
        registerRequest.setName("New User");

        when(passwordHasher.hash("rawPassword")).thenReturn("hashedPassword");

        authService.register(registerRequest);

        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldReturnTokenWhenCredentialsAreValid() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(user));
        when(passwordHasher.verify(loginRequest.getPassword(), user.getPassword())).thenReturn(true);
        when(jwtService.generateToken(user.getEmail())).thenReturn("dummyToken");

        com.furbo.adapter.dto.LoginResponseDTO response = authService.login(loginRequest);

        assertEquals("dummyToken", response.getToken());
        assertEquals("Test User", response.getName());
        assertTrue(response.getIsSuperuser());
        verify(jwtService).generateToken(user.getEmail());
    }

    @Test
    void shouldHandleNullSuperuserGracefully() {
        user.setIsSuperuser(null);
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(user));
        when(passwordHasher.verify(loginRequest.getPassword(), user.getPassword())).thenReturn(true);
        when(jwtService.generateToken(user.getEmail())).thenReturn("dummyToken");

        com.furbo.adapter.dto.LoginResponseDTO response = authService.login(loginRequest);

        assertFalse(response.getIsSuperuser());
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldThrowExceptionWhenPasswordIsInvalid() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(user));
        when(passwordHasher.verify(loginRequest.getPassword(), user.getPassword())).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldThrowInvalidCredentialsWhenUserNotFound() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));

        verifyNoInteractions(passwordHasher, jwtService);
    }

    @Test
    void refresh_nullHeader_throwsBusinessRuleException() {
        assertThrows(com.furbo.exceptions.BusinessRuleException.class, () -> authService.refresh(null));
    }

    @Test
    void refresh_invalidHeader_throwsBusinessRuleException() {
        assertThrows(com.furbo.exceptions.BusinessRuleException.class, () -> authService.refresh("Basic token"));
    }

    @Test
    void refresh_invalidToken_throwsBusinessRuleException() {
        when(jwtService.validateToken("invalidToken")).thenReturn(false);
        assertThrows(com.furbo.exceptions.BusinessRuleException.class, () -> authService.refresh("Bearer invalidToken"));
    }

    @Test
    void refresh_userNotFound_throwsNotFoundException() {
        when(jwtService.validateToken("validToken")).thenReturn(true);
        when(jwtService.getEmailFromToken("validToken")).thenReturn("unknown@furbo.com");
        when(userRepository.findByEmail("unknown@furbo.com")).thenReturn(Optional.empty());

        assertThrows(com.furbo.exceptions.NotFoundException.class, () -> authService.refresh("Bearer validToken"));
    }

    @Test
    void refresh_success_returnsNewToken() {
        when(jwtService.validateToken("validToken")).thenReturn(true);
        when(jwtService.getEmailFromToken("validToken")).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(jwtService.refreshToken("validToken")).thenReturn("newToken");

        com.furbo.adapter.dto.LoginResponseDTO response = authService.refresh("Bearer validToken");

        assertEquals("newToken", response.getToken());
        assertEquals(user.getName(), response.getName());
        assertEquals(user.getEmail(), response.getEmail());
        assertTrue(response.getIsSuperuser());
    }
}
