package com.furbo.controller;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.adapter.dto.RankingItemDTO;
import com.furbo.adapter.dto.PlayerQuoteDTO;
import com.furbo.adapter.dto.PlayerStatsDTO;
import com.furbo.model.Player;
import com.furbo.service.PlayerService;
import com.furbo.service.ranking.RankingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/players")
@Validated
@Tag(name = "Jugadores", description = "Endpoints de jugadores, catálogo, ranking y estadísticas")
public class PlayerController {

    private final PlayerService playerService;
    private final RankingService rankingService;

    public PlayerController(PlayerService playerService, RankingService rankingService) {
        this.playerService = playerService;
        this.rankingService = rankingService;
    }

    @Operation(summary = "Obtener detalle de un jugador por ID")
    @ApiResponse(responseCode = "200", description = "Jugador encontrado")
    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
    @GetMapping("/{id:\\d+}")
    public ResponseEntity<Player> getPlayer(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getPlayer(id));
    }

    @Operation(summary = "Obtener catálogo de jugadores (con caché o fecha histórica)")
    @ApiResponse(responseCode = "200", description = "Catálogo obtenido")
    @ApiResponse(responseCode = "304", description = "No modificado (ETag)")
    @GetMapping
    public ResponseEntity<?> getPlayers(
            @RequestParam(required = false) String league,
            @RequestParam(required = false) String team,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            WebRequest webRequest) {

        if (date != null) {
            Page<PlayerCatalogDTO> result = playerService.getPlayersCatalog(league, position, name, date, PageRequest.of(page, size));
            return ResponseEntity.ok(result);
        }

        String version = rankingService.getVersion();
        String etagHash = Integer.toHexString(Objects.hash(league, team, position, name, page, size));
        String etag = "\"" + version + "-" + etagHash + "\"";

        if (webRequest.checkNotModified(etag)) {
            return ResponseEntity.status(304).eTag(etag).build();
        }

        Page<PlayerCatalogDTO> result = rankingService.getCatalogPage(league, position, name, PageRequest.of(page, size));
        return ResponseEntity.ok()
                .eTag(etag)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-cache")
                .body(result);
    }

    @Operation(summary = "Obtener ranking optimizado de jugadores")
    @ApiResponse(responseCode = "200", description = "Ranking obtenido")
    @ApiResponse(responseCode = "304", description = "No modificado (ETag)")
    @GetMapping("/ranking")
    public ResponseEntity<?> getRanking(
            @RequestParam(required = false) String league,
            @RequestParam(required = false) String position,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            WebRequest webRequest) {

        String version = rankingService.getVersion();
        String etagHash = Integer.toHexString(Objects.hash(league, position, page, size));
        String etag = "\"" + version + "-" + etagHash + "\"";

        if (webRequest.checkNotModified(etag)) {
            return ResponseEntity.status(304).eTag(etag).build();
        }

        Page<RankingItemDTO> result = rankingService.getRanking(league, position, PageRequest.of(page, size));
        return ResponseEntity.ok()
                .eTag(etag)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-cache")
                .body(result);
    }

    @Operation(summary = "Obtener historial de cotizaciones de un jugador")
    @ApiResponse(responseCode = "200", description = "Historial obtenido")
    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
    @ApiResponse(responseCode = "422", description = "Rango de fechas inválido")
    @GetMapping("/{id:\\d+}/quotes")
    public ResponseEntity<List<PlayerQuoteDTO>> getPlayerQuotes(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(playerService.getPlayerQuotes(id, from, to));
    }

    @Operation(summary = "Obtener estadísticas de temporada de un jugador (WhoScored)")
    @ApiResponse(responseCode = "200", description = "Estadísticas obtenidas")
    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
    @GetMapping("/{id:\\d+}/stats")
    public ResponseEntity<List<PlayerStatsDTO>> getPlayerStats(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getPlayerStats(id));
    }
}
