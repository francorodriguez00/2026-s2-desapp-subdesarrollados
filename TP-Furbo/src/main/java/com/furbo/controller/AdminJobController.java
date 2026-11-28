package com.furbo.controller;

import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.adapter.dto.AdminJobsStatusDTO;
import com.furbo.adapter.dto.ErrorResponseDTO;
import com.furbo.service.admin.AdminJobService;
import com.furbo.service.admin.JobType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/jobs")
@Tag(name = "Administración")
public class AdminJobController {

    private final AdminJobService adminJobService;

    public AdminJobController(AdminJobService adminJobService) {
        this.adminJobService = adminJobService;
    }

    @GetMapping
    @Operation(summary = "Estado de los procesos administrativos")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actual y últimos jobs por tipo")
    })
    public ResponseEntity<AdminJobsStatusDTO> getStatus() {
        return ResponseEntity.ok(adminJobService.getStatus());
    }

    @PostMapping("/players-sync")
    @Operation(summary = "Actualizar jugadores (cadena completa)")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Proceso iniciado correctamente", content = @Content(schema = @Schema(implementation = AdminJobDTO.class))),
        @ApiResponse(responseCode = "409", description = "Ya hay un proceso en curso", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminJobDTO> playersSync() {
        AdminJobDTO job = adminJobService.startJob(JobType.PLAYERS_SYNC);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @PostMapping("/football-data")
    @Operation(summary = "Traer jugadores de football-data")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Proceso iniciado correctamente", content = @Content(schema = @Schema(implementation = AdminJobDTO.class))),
        @ApiResponse(responseCode = "409", description = "Ya hay un proceso en curso", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminJobDTO> footballData() {
        AdminJobDTO job = adminJobService.startJob(JobType.FOOTBALL_DATA);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @PostMapping("/whoscored")
    @Operation(summary = "Actualizar estadísticas de WhoScored")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Proceso iniciado correctamente", content = @Content(schema = @Schema(implementation = AdminJobDTO.class))),
        @ApiResponse(responseCode = "409", description = "Ya hay un proceso en curso", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminJobDTO> whoscored() {
        AdminJobDTO job = adminJobService.startJob(JobType.WHOSCORED);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @PostMapping("/whoscored-import")
    @Operation(summary = "Importar cache de WhoScored")
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Proceso iniciado correctamente", content = @Content(schema = @Schema(implementation = AdminJobDTO.class))),
        @ApiResponse(responseCode = "409", description = "Ya hay un proceso en curso", content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    public ResponseEntity<AdminJobDTO> whoscoredImport() {
        AdminJobDTO job = adminJobService.startJob(JobType.WHOSCORED_IMPORT);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }
}
