package com.furbo.controller;

import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.adapter.dto.ErrorResponseDTO;
import com.furbo.model.StrategyConfig;
import com.furbo.model.StrategyConfigData;
import com.furbo.service.QuotationService;
import com.furbo.config.StrategyConfigValidator;
import com.furbo.service.admin.AdminJobService;
import com.furbo.service.admin.JobType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/valuation")
public class ValuationAdminController {

    private final QuotationService service;
    private final StrategyConfigValidator validator;
    private final AdminJobService adminJobService;

    public ValuationAdminController(QuotationService service, StrategyConfigValidator validator, AdminJobService adminJobService) {
        this.service = service;
        this.validator = validator;
        this.adminJobService = adminJobService;
    }

    @GetMapping("/strategies")
    @Operation(summary = "Lista todas las configuraciones")
    public ResponseEntity<List<StrategyConfig>> listStrategies() {
        return ResponseEntity.ok(service.listAllConfigs());
    }

    @PutMapping("/active")
    @Operation(summary = "Activa una estrategia")
    public ResponseEntity<?> activate(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("strategyCode");
        Integer version = body.containsKey("version") ? (Integer) body.get("version") : null;
        
        if (version == null) {
            service.activateLatest(code);
        } else {
            service.activate(code, version);
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping("/strategies/{code}")
    @Operation(summary = "Crea nueva versión de estrategia")
    public ResponseEntity<?> updateStrategy(@PathVariable String code, @RequestBody StrategyConfigData data) {
        validator.validate(data);
        service.createNewVersion(code, data);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/recalculate")
    @Operation(summary = "Recalcula todo")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Proceso iniciado correctamente", content = @Content(schema = @Schema(implementation = AdminJobDTO.class))),
        @ApiResponse(responseCode = "409", description = "Ya hay un proceso en curso", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminJobDTO> recalculate() {
        AdminJobDTO job = adminJobService.startJob(JobType.RECALCULATE);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }
}
