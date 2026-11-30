package com.furbo.controller;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.adapter.dto.RankingItemDTO;
import com.furbo.adapter.dto.PlayerQuoteDTO;
import com.furbo.adapter.dto.PlayerStatsDTO;
import com.furbo.exceptions.BusinessRuleException;
import com.furbo.exceptions.NotFoundException;
import com.furbo.model.Player;
import com.furbo.model.PlayerQuote;
import com.furbo.model.PlayerSeasonStats;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.PlayerSeasonStatsRepository;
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
import java.util.stream.Collectors;

@RestController
@RequestMapping("/players")
@Validated
@Tag(name = "Jugadores", description = "Endpoints de jugadores, catálogo, ranking y estadísticas")
public class PlayerController {

    private final PlayerRepository playerRepository;
    private final PlayerQuoteRepository playerQuoteRepository;
    private final PlayerSeasonStatsRepository playerSeasonStatsRepository;
    private final RankingService rankingService;

    public PlayerController(PlayerRepository playerRepository,
                            PlayerQuoteRepository playerQuoteRepository,
                            PlayerSeasonStatsRepository playerSeasonStatsRepository,
                            RankingService rankingService) {
        this.playerRepository = playerRepository;
        this.playerQuoteRepository = playerQuoteRepository;
        this.playerSeasonStatsRepository = playerSeasonStatsRepository;
        this.rankingService = rankingService;
    }

    @Operation(summary = "Obtener detalle de un jugador por ID")
    @ApiResponse(responseCode = "200", description = "Jugador encontrado")
    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
    @GetMapping("/{id:\\d+}")
    public ResponseEntity<Player> getPlayer(@PathVariable Long id) {
        return ResponseEntity.of(playerRepository.findById(id));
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
            Page<PlayerCatalogDTO> result = playerRepository.findPlayersCatalog(
                    league == null ? "" : league,
                    position == null ? "" : position,
                    name == null ? "" : name,
                    date,
                    PageRequest.of(page, size));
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

        if (!playerRepository.existsById(id)) {
            throw new NotFoundException("Jugador no encontrado con ID: " + id);
        }

        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("La fecha 'from' no puede ser posterior a 'to'");
        }

        List<PlayerQuote> quotes = playerQuoteRepository.findByPlayerIdAndDateRangeOrderByCalculatedAtAsc(id, from, to);
        List<PlayerQuoteDTO> dtos = quotes.stream()
                .map(q -> new PlayerQuoteDTO(
                        q.getCalculatedAt(),
                        q.getPrice(),
                        q.getScore(),
                        q.getStrategyCode(),
                        q.getStrategyVersion(),
                        q.getTrigger() != null ? q.getTrigger().name() : null
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    @Operation(summary = "Obtener estadísticas de temporada de un jugador (WhoScored)")
    @ApiResponse(responseCode = "200", description = "Estadísticas obtenidas")
    @ApiResponse(responseCode = "404", description = "Jugador no encontrado")
    @GetMapping("/{id:\\d+}/stats")
    public ResponseEntity<List<PlayerStatsDTO>> getPlayerStats(@PathVariable Long id) {
        if (!playerRepository.existsById(id)) {
            throw new NotFoundException("Jugador no encontrado con ID: " + id);
        }

        List<PlayerSeasonStats> stats = playerSeasonStatsRepository.findByPlayerIdOrderBySeasonIdDescMinsPlayedDesc(id);
        List<PlayerStatsDTO> dtos = stats.stream()
                .map(s -> new PlayerStatsDTO(
                        s.getSeasonName(),
                        s.getTeamName(),
                        s.getTournamentName(),
                        s.getPositionText(),
                        s.getAge(),
                        s.getHeight(),
                        s.getWeight(),
                        s.getApps(),
                        s.getSubOn(),
                        s.getMinsPlayed(),
                        s.getRating(),
                        s.getGoals(),
                        s.getAssists(),
                        s.getManOfTheMatch(),
                        s.getShotsPerGame(),
                        s.getDribbleWonPerGame(),
                        s.getKeyPassPerGame(),
                        s.getTotalPassesPerGame(),
                        s.getPassSuccess(),
                        s.getAccurateCrossesPerGame(),
                        s.getAccurateLongPassPerGame(),
                        s.getAccurateThroughBallPerGame(),
                        s.getTacklePerGame(),
                        s.getInterceptionPerGame(),
                        s.getClearancePerGame(),
                        s.getAerialWonPerGame(),
                        s.getOutfielderBlockPerGame(),
                        s.getYellowCards(),
                        s.getRedCards(),
                        s.getFoulsPerGame(),
                        s.getFoulGivenPerGame(),
                        s.getDispossessedPerGame(),
                        s.getTurnoverPerGame(),
                        s.getWasDribbledPerGame(),
                        s.getUpdatedAt()
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }
}
