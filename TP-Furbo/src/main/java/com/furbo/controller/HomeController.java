package com.furbo.controller;

import com.furbo.adapter.dto.MarketMoversDTO;
import com.furbo.adapter.dto.WeeklyTrendsDTO;
import com.furbo.adapter.dto.ErrorResponseDTO;
import com.furbo.service.home.MarketMoversService;
import com.furbo.service.home.WeeklyTrendsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/home")
@Tag(name = "Inicio", description = "Endpoints para el bloque de inicio del usuario")
@RequiredArgsConstructor
public class HomeController {

    private final WeeklyTrendsService weeklyTrendsService;
    private final MarketMoversService marketMoversService;

    @Operation(summary = "Obtener tendencias de la semana de jugadores")
    @ApiResponse(responseCode = "200", description = "Tendencias obtenidas exitosamente", content = @Content(schema = @Schema(implementation = WeeklyTrendsDTO.class)))
    @ApiResponse(responseCode = "401", description = "No autenticado", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @GetMapping("/trends")
    public ResponseEntity<WeeklyTrendsDTO> getTrends() {
        return ResponseEntity.ok(weeklyTrendsService.getTrends());
    }

    @Operation(summary = "Obtener movimientos del mercado (oportunidades y más operados)")
    @ApiResponse(responseCode = "200", description = "Movimientos del mercado obtenidos exitosamente", content = @Content(schema = @Schema(implementation = MarketMoversDTO.class)))
    @ApiResponse(responseCode = "401", description = "No autenticado", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    @GetMapping("/market")
    public ResponseEntity<MarketMoversDTO> getMarket(Principal principal) {
        String email = principal != null ? principal.getName() : null;
        return ResponseEntity.ok(marketMoversService.getMarket(email));
    }
}
