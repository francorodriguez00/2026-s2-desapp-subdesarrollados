package com.furbo.unit.service;

import com.furbo.exceptions.NotFoundException;
import com.furbo.model.User;
import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.UserRepository;
import com.furbo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PortfolioRepository portfolioRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        userService = new UserService(userRepository, portfolioRepository);
    }

    @Test
    void findUserIdByEmail_nullEmail_throwsNotFound() {
        assertThrows(NotFoundException.class, () -> userService.findUserIdByEmail(null));
    }

    @Test
    void findUserIdByEmail_nonExistent_throwsNotFound() {
        when(userRepository.findByEmail("test@furbo.com")).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> userService.findUserIdByEmail("test@furbo.com"));
    }

    @Test
    void findUserIdByEmail_exists_returnsId() {
        User u = new User();
        u.setId(10L);
        when(userRepository.findByEmail("test@furbo.com")).thenReturn(Optional.of(u));
        assertEquals(10L, userService.findUserIdByEmail("test@furbo.com"));
    }
}
