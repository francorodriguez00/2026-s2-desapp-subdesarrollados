package com.furbo.controller;

import com.furbo.adapter.dto.AdminMetricsDTO;
import com.furbo.adapter.dto.ErrorResponseDTO;
import com.furbo.service.metrics.AdminMetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/metrics")
@Tag(name = "Administración")
@Validated
public class AdminMetricsController {

    private final AdminMetricsService adminMetricsService;

    public AdminMetricsController(AdminMetricsService adminMetricsService) {
        this.adminMetricsService = adminMetricsService;
    }

    @GetMapping
    @Operation(summary = "Métricas técnicas y de negocio del sistema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Métricas obtenidas con éxito", content = @Content(schema = @Schema(implementation = AdminMetricsDTO.class))),
        @ApiResponse(responseCode = "400", description = "Parámetro days inválido", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminMetricsDTO> getMetrics(
            @RequestParam(defaultValue = "7") @Min(1) @Max(365) int days) {
        AdminMetricsDTO metrics = adminMetricsService.getMetrics(days);
        return ResponseEntity.ok(metrics);
    }
}
