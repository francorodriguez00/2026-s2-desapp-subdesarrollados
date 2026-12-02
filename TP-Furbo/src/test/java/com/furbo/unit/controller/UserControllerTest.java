package com.furbo.unit.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.controller.UserController;
import com.furbo.model.Transaction;
import com.furbo.model.User;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.TransactionRepository;
import com.furbo.repository.UserRepository;
import com.furbo.service.PortfolioService;
import com.furbo.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.furbo.model.Player;
import java.security.Principal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = {UserController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
public class UserControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private PortfolioService portfolioService;
    @MockBean private TransactionRepository transactionRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private PlayerRepository playerRepository;

    private static final Principal PRINCIPAL = () -> "test@furbo.com";

    @Nested
    class PortfolioTests {
        @Test
        void getPortfolio_ExistingUser_Returns200() throws Exception {
            when(portfolioService.getPortfolioForUserEmail("test@furbo.com")).thenReturn(new com.furbo.adapter.dto.PortfolioResponseDTO());

            mockMvc.perform(get("/users/portfolio")
                    .principal(PRINCIPAL)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        void getPortfolio_NonExistingUser_Returns404() throws Exception {
            when(portfolioService.getPortfolioForUserEmail("test@furbo.com")).thenThrow(new java.util.NoSuchElementException());

            mockMvc.perform(get("/users/portfolio")
                    .principal(PRINCIPAL))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class TransactionTests {
        @Test
        void getTransactions_Returns200() throws Exception {
            User user = new User();
            user.setId(1L);
            user.setEmail("test@furbo.com");
            Transaction tx = new Transaction();
            tx.setOperationId("OP1");
            tx.setPlayerId(2L);
            tx.setBuyerId(1L);
            tx.setSellerId(3L);
            tx.setQuantity(1);
            tx.setUnitPrice(java.math.BigDecimal.TEN);
            tx.setCreatedAt(java.time.LocalDateTime.now());
            
            when(userRepository.findByEmail("test@furbo.com")).thenReturn(Optional.of(user));
            when(transactionRepository.findByBuyerIdOrSellerId(1L, 1L)).thenReturn(List.of(tx));
            when(playerRepository.findById(2L)).thenReturn(Optional.of(new com.furbo.model.Player()));

            mockMvc.perform(get("/users/transactions")
                    .principal(PRINCIPAL)
                    .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk());
        }

        @Test
        void getTransactions_WithFilters_Returns200() throws Exception {
            User user = new User();
            user.setId(1L);
            user.setEmail("test@furbo.com");

            Transaction tx1 = new Transaction();
            tx1.setOperationId("OP1");
            tx1.setPlayerId(0L);
            tx1.setBuyerId(1L);
            tx1.setSellerId(0L);
            tx1.setQuantity(0);
            tx1.setUnitPrice(java.math.BigDecimal.valueOf(100));
            tx1.setCreatedAt(java.time.LocalDateTime.now());

            Transaction tx2 = new Transaction();
            tx2.setOperationId("OP2");
            tx2.setPlayerId(2L);
            tx2.setBuyerId(1L);
            tx2.setSellerId(3L);
            tx2.setQuantity(1);
            tx2.setUnitPrice(java.math.BigDecimal.TEN);
            tx2.setCreatedAt(java.time.LocalDateTime.now().minusDays(1));

            when(userRepository.findByEmail("test@furbo.com")).thenReturn(Optional.of(user));
            when(transactionRepository.findByBuyerIdOrSellerId(1L, 1L)).thenReturn(List.of(tx1, tx2));
            Player p = new Player();
            p.setName("Messi");
            when(playerRepository.findById(2L)).thenReturn(Optional.of(p));

            mockMvc.perform(get("/users/transactions")
                    .principal(PRINCIPAL)
                    .param("type", "DEPÓSITO")
                    .param("sort", "ASC"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/users/transactions")
                    .principal(PRINCIPAL)
                    .param("type", "COMPRA")
                    .param("playerName", "Messi")
                    .param("sort", "DESC"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    class DepositTests {
        @Test
        void deposit_ValidAmount_Returns200() throws Exception {
            User user = new User();
            user.setId(1L);
            user.setEmail("test@furbo.com");
            user.setBalance(java.math.BigDecimal.TEN);

            when(userRepository.findByEmail("test@furbo.com")).thenReturn(Optional.of(user));

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/users/credits/deposit")
                    .principal(PRINCIPAL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amount\": 50}"))
                    .andExpect(status().isOk());
        }

        @Test
        void deposit_InvalidAmount_Returns400() throws Exception {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/users/credits/deposit")
                    .principal(PRINCIPAL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amount\": -10}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
