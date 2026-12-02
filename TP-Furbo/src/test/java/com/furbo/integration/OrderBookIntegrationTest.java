package com.furbo.integration;

import com.furbo.controller.OrderController;
import com.furbo.model.Order;
import com.furbo.model.Player;
import com.furbo.model.User;
import com.furbo.repository.OrderRepository;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.UserRepository;
import com.furbo.service.SuperuserTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

class OrderBookIntegrationTest extends BaseIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired PlayerRepository playerRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired SuperuserTokenService tokenService;

    @Test
    void limitSellYLimitBuy_seCruzanCorrectamente() {
        Player p = crearJugador();
        String sellerEmail = usuarioConSaldo("10000");
        String buyerEmail = usuarioConSaldo("10000");
        String sellerToken = login(sellerEmail);
        String buyerToken = login(buyerEmail);

        rest.exchange("/orders/buy", HttpMethod.POST,
                new HttpEntity<>(new OrderController.BuyRequest(p.getId(), 2), bearer(sellerToken)), Void.class);

        var sellRes = rest.exchange("/orders", HttpMethod.POST,
                new HttpEntity<>(new OrderController.OrderRequest(p.getId(), Order.OrderSide.SELL, Order.OrderType.LIMIT, new BigDecimal("1.00"), 2), bearer(sellerToken)), Object.class);
        assertThat(sellRes.getStatusCode()).isEqualTo(HttpStatus.OK);

        var buyRes = rest.exchange("/orders", HttpMethod.POST,
                new HttpEntity<>(new OrderController.OrderRequest(p.getId(), Order.OrderSide.BUY, Order.OrderType.LIMIT, new BigDecimal("1.00"), 2), bearer(buyerToken)), Object.class);
        assertThat(buyRes.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getMyOrders_devuelveOrdenesAbiertasOPartiales() {
        Player p = crearJugador();
        String email = usuarioConSaldo("10000");
        String token = login(email);

        rest.exchange("/orders/buy", HttpMethod.POST,
                new HttpEntity<>(new OrderController.BuyRequest(p.getId(), 10), bearer(token)), Void.class);

        rest.exchange("/orders", HttpMethod.POST,
                new HttpEntity<>(new OrderController.OrderRequest(p.getId(), Order.OrderSide.SELL, Order.OrderType.LIMIT, new BigDecimal("1.00"), 5), bearer(token)), Object.class);

        var res = rest.exchange("/orders/my", HttpMethod.GET,
                new HttpEntity<>(bearer(token)), List.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody()).isNotEmpty();
    }

    private Player crearJugador() {
        Player p = playerRepository.save(Player.builder()
                .externalId(ThreadLocalRandom.current().nextLong(1_000_000L, Long.MAX_VALUE))
                .name("Jugador " + UUID.randomUUID())
                .build());
        tokenService.asignarTokens(p);
        return p;
    }

    private String usuarioConSaldo(String saldo) {
        String email = registrarUsuario();
        User u = userRepository.findByEmail(email).orElseThrow();
        u.setBalance(new BigDecimal(saldo));
        userRepository.save(u);
        return email;
    }
}
