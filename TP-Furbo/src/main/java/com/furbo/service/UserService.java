package com.furbo.service;

import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PortfolioRepository portfolioRepository;

    public UserService(UserRepository userRepository, PortfolioRepository portfolioRepository) {
        this.userRepository = userRepository;
        this.portfolioRepository = portfolioRepository;
    }
    public Long findUserIdByEmail(String email) {
        if (email == null) {
            throw new com.furbo.exceptions.NotFoundException("Email no puede ser nulo");
        }
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new com.furbo.exceptions.NotFoundException("Usuario no encontrado con email: " + email))
                .getId();
    }
}
