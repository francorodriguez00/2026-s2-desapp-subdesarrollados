package com.furbo.service;

import com.furbo.adapter.dto.LoginRequestDTO;
import com.furbo.adapter.dto.LoginResponseDTO;
import com.furbo.adapter.dto.RegisterRequestDTO;
import com.furbo.exceptions.InvalidCredentialsException;
import com.furbo.model.Portfolio;
import com.furbo.model.User;
import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.UserRepository;
import com.furbo.security.JwtService;
import com.furbo.security.PasswordHasher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Transactional
    public void register(RegisterRequestDTO dto) {
        User user = new User();
        user.setEmail(dto.getEmail());
        user.setPassword(passwordHasher.hash(dto.getPassword()));
        user.setName(dto.getName());
        user.setBalance(java.math.BigDecimal.valueOf(100));
        user.setIsSuperuser(false);
        userRepository.save(user);

        Portfolio portfolio = new Portfolio();
        portfolio.setUser(user);
        portfolioRepository.save(portfolio);
    }

    @Transactional
    public LoginResponseDTO login(LoginRequestDTO loginRequest) {
        Optional<User> userOpt = userRepository.findByEmail(loginRequest.getEmail());
        if (userOpt.isPresent() && passwordHasher.verify(loginRequest.getPassword(), userOpt.get().getPassword())) {
            User user = userOpt.get();
            String token = jwtService.generateToken(user.getEmail());
            Boolean isSuperuser = Boolean.TRUE.equals(user.getIsSuperuser());
            return new LoginResponseDTO(token, user.getName(), user.getEmail(), isSuperuser);
        }
        throw new InvalidCredentialsException("Invalid credentials");
    }

    public LoginResponseDTO refresh(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new com.furbo.exceptions.BusinessRuleException("Token no proporcionado");
        }
        String token = authHeader.substring(7);
        if (!jwtService.validateToken(token)) {
            throw new com.furbo.exceptions.BusinessRuleException("Token inválido o expirado");
        }
        String email = jwtService.getEmailFromToken(token);
        User user = userRepository.findByEmail(email).orElseThrow(() -> new com.furbo.exceptions.NotFoundException("Usuario no encontrado"));
        String newToken = jwtService.refreshToken(token);
        Boolean isSuperuser = Boolean.TRUE.equals(user.getIsSuperuser());
        return new LoginResponseDTO(newToken, user.getName(), user.getEmail(), isSuperuser);
    }
}
