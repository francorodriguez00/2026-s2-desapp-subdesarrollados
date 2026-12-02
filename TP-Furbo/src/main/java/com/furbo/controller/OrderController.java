package com.furbo.controller;

import com.furbo.model.Order;
import com.furbo.service.OrderService;
import com.furbo.repository.UserRepository;
import com.furbo.repository.OrderRepository;
import com.furbo.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PlayerRepository playerRepository;

    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody OrderRequest request, Principal principal) {
        Long userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        OrderService.OrderResultDTO result = orderService.createOrder(
                userId, request.playerId(), request.side(), request.type(), request.price(), request.quantity()
        );
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> cancelOrder(@PathVariable Long id, Principal principal) {
        Long userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        orderService.cancelOrder(userId, id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyOrders(Principal principal) {
        Long userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        List<Order> orders = orderRepository.findByUserIdAndStatusIn(userId, List.of(Order.OrderStatus.OPEN, Order.OrderStatus.PARTIAL));
        List<OrderResponseDTO> dtos = orders.stream().map(o -> {
            String pName = playerRepository.findById(o.getPlayerId()).map(com.furbo.model.Player::getName).orElse("Desconocido");
            return new OrderResponseDTO(
                    o.getId(), o.getPlayerId(), pName, o.getSide(), o.getType(), o.getStatus(),
                    o.getPrice(), o.getQuantityOriginal(), o.getQuantityRemaining(), o.getCreatedAt()
            );
        }).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @PostMapping("/sell")
    public ResponseEntity<?> sell(@RequestBody SellRequest request, Principal principal) {
        Long userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        orderService.sell(userId, request.playerId(), request.quantity());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/buy")
    public ResponseEntity<?> buy(@RequestBody BuyRequest request, Principal principal) {
        Long userId = userRepository.findByEmail(principal.getName()).orElseThrow().getId();
        OrderService.OrderResultDTO result = orderService.buy(userId, request.playerId(), request.quantity());
        return ResponseEntity.ok(result);
    }

    public record OrderRequest(
            Long playerId,
            Order.OrderSide side,
            Order.OrderType type,
            BigDecimal price,
            int quantity
    ) {}

    public record OrderResponseDTO(
            Long id,
            Long playerId,
            String playerName,
            Order.OrderSide side,
            Order.OrderType type,
            Order.OrderStatus status,
            BigDecimal price,
            int quantityOriginal,
            int quantityRemaining,
            LocalDateTime createdAt
    ) {}

    public record SellRequest(Long playerId, int quantity) {}
    public record BuyRequest(Long playerId, int quantity) {}
}
