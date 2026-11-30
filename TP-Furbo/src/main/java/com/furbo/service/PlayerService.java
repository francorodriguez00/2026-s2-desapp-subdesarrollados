package com.furbo.service;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.adapter.dto.PlayerQuoteDTO;
import com.furbo.adapter.dto.PlayerStatsDTO;
import com.furbo.adapter.dto.external.CompetitionTeamsDTO;
import com.furbo.adapter.dto.external.PlayerDTO;
import com.furbo.adapter.dto.external.TeamDetailDTO;
import com.furbo.exceptions.BusinessRuleException;
import com.furbo.exceptions.InvalidFilterException;
import com.furbo.exceptions.NotFoundException;
import com.furbo.model.Player;
import com.furbo.model.PlayerQuote;
import com.furbo.model.PlayerSeasonStats;
import com.furbo.model.enums.League;
import com.furbo.model.enums.PlayerPosition;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.PlayerSeasonStatsRepository;
import com.furbo.repository.specs.PlayerSpecs;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Service
public class PlayerService {

    private static final Logger log = LoggerFactory.getLogger(PlayerService.class);
    private final PlayerRepository playerRepository;
    private final PlayerQuoteRepository playerQuoteRepository;
    private final PlayerSeasonStatsRepository playerSeasonStatsRepository;
    private final RestTemplate restTemplate;
    private final com.furbo.service.SuperuserTokenService tokenService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final long requestDelayMs;
    private final long rateLimitBackoffMs;
    private static final String API_URL = "https://api.football-data.org/v4";
    private static final java.util.Set<String> SORTABLE = java.util.Set.of("id", "name", "team", "league", "position", "nationality");

    public PlayerService(PlayerRepository playerRepository, 
                         PlayerQuoteRepository playerQuoteRepository,
                         PlayerSeasonStatsRepository playerSeasonStatsRepository,
                         RestTemplate restTemplate, 
                         com.furbo.service.SuperuserTokenService tokenService,
                         org.springframework.context.ApplicationEventPublisher eventPublisher,
                         @Value("${football-api.request-delay-ms:6500}") long requestDelayMs,
                         @Value("${football-api.rate-limit-backoff-ms:45000}") long rateLimitBackoffMs) {
        this.playerRepository = playerRepository;
        this.playerQuoteRepository = playerQuoteRepository;
        this.playerSeasonStatsRepository = playerSeasonStatsRepository;
        this.restTemplate = restTemplate;
        this.tokenService = tokenService;
        this.eventPublisher = eventPublisher;
        this.requestDelayMs = requestDelayMs;
        this.rateLimitBackoffMs = rateLimitBackoffMs;
    }

    public Player getPlayer(Long id) {
        return playerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Jugador no encontrado con ID: " + id));
    }

    public Page<PlayerCatalogDTO> getPlayersCatalog(String league, String position, String name, LocalDateTime date, Pageable pageable) {
        return playerRepository.findPlayersCatalog(
                league == null ? "" : league,
                position == null ? "" : position,
                name == null ? "" : name,
                date,
                pageable);
    }

    public List<PlayerQuoteDTO> getPlayerQuotes(Long id, LocalDateTime from, LocalDateTime to) {
        getPlayer(id);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("La fecha 'from' no puede ser posterior a 'to'");
        }
        LocalDateTime start = from != null ? from : LocalDateTime.of(1900, 1, 1, 0, 0);
        LocalDateTime end = to != null ? to : LocalDateTime.of(9999, 12, 31, 23, 59, 59);

        List<PlayerQuote> quotes = playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(id, start, end);
        return quotes.stream()
                .map(q -> new PlayerQuoteDTO(
                        q.getCalculatedAt(),
                        q.getPrice(),
                        q.getScore(),
                        q.getStrategyCode(),
                        q.getStrategyVersion(),
                        q.getTrigger() != null ? q.getTrigger().name() : null
                ))
                .toList();
    }

    public List<PlayerStatsDTO> getPlayerStats(Long id) {
        getPlayer(id);
        List<PlayerSeasonStats> stats = playerSeasonStatsRepository.findByPlayerIdOrderBySeasonIdDescMinsPlayedDesc(id);
        return stats.stream()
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
                .toList();
    }

    private UpsertCount upsertPlayers(String leagueCode, List<PlayerSnapshot> incoming) {
        java.util.Map<Long, PlayerSnapshot> byExternalId = new java.util.LinkedHashMap<>();
        incoming.forEach(s -> byExternalId.put(s.externalId(), s));

        java.util.Map<Long, Player> existing = playerRepository
                .findByExternalIdIn(byExternalId.keySet()).stream()
                .collect(java.util.stream.Collectors.toMap(Player::getExternalId, java.util.function.Function.identity()));

        List<Player> toSave = new ArrayList<>();
        List<Player> newPlayers = new ArrayList<>();
        int updated = 0;
        int news = 0;
        for (PlayerSnapshot s : byExternalId.values()) {
            boolean isNew = !existing.containsKey(s.externalId());
            Player p = existing.getOrDefault(s.externalId(), new Player());
            p.setExternalId(s.externalId());
            p.setName(s.name());
            p.setPosition(s.position());
            p.setNationality(s.nationality());
            p.setTeam(s.team());
            p.setLeague(leagueCode);
            toSave.add(p);
            if (isNew) {
                newPlayers.add(p);
                news++;
            } else {
                updated++;
            }
        }
        playerRepository.saveAll(toSave);
        newPlayers.forEach(tokenService::asignarTokens);
        return new UpsertCount(news, updated);
    }

    private record UpsertCount(int newCount, int updatedCount) {}
    private record PlayerSnapshot(Long externalId, String name, String position, String nationality, String team) {}

    public record PlayerFetchResult(int newCount, int updatedCount, List<String> errorLeagues) {}

    public Page<Player> getPlayers(String league, String team, String position, String name, Pageable pageable) {
        String leagueCode = null;
        if (StringUtils.hasText(league)) {
            leagueCode = League.parse(league)
                    .orElseThrow(() -> new InvalidFilterException("La liga solicitada no existe"))
                    .name();
        }

        String positionValue = null;
        if (StringUtils.hasText(position)) {
            positionValue = PlayerPosition.parse(position)
                    .orElseThrow(() -> new InvalidFilterException("La posición solicitada no existe"))
                    .apiValue();
        }

        String teamValue = StringUtils.hasText(team) ? team.trim() : null;
        String nameValue = StringUtils.hasText(name) ? name.trim() : null;

        pageable.getSort().forEach(order -> {
            if (!SORTABLE.contains(order.getProperty()))
                throw new InvalidFilterException("Campo de orden no válido: " + order.getProperty());
        });

        return playerRepository.findAll(
                PlayerSpecs.withFilters(leagueCode, teamValue, positionValue, nameValue), pageable);
    }

    public PlayerFetchResult fetchAndSavePlayers(Consumer<String> progress) {
        int totalNew = 0;
        int totalUpdated = 0;
        List<String> errorLeagues = new ArrayList<>();
        League[] leagues = League.values();
        for (int i = 0; i < leagues.length; i++) {
            League league = leagues[i];
            String leagueCode = league.name();
            if (progress != null) {
                progress.accept("Liga " + (i + 1) + "/" + leagues.length + ": " + leagueCode);
            }
            try {
                CompetitionTeamsDTO competition = fetch(API_URL + "/competitions/" + leagueCode + "/teams", CompetitionTeamsDTO.class);
                
                if (competition != null && competition.getTeams() != null) {
                    List<PlayerSnapshot> snapshots = new ArrayList<>();
                    for (var team : competition.getTeams()) {
                        TeamDetailDTO teamDetail = fetch(API_URL + "/teams/" + team.getId(), TeamDetailDTO.class);
                        
                        if (teamDetail != null && teamDetail.getSquad() != null) {
                            for (PlayerDTO p : teamDetail.getSquad()) {
                                if (p.getId() != null) {
                                    snapshots.add(new PlayerSnapshot(p.getId(), p.getName(), p.getPosition(), p.getNationality(), teamDetail.getName()));
                                }
                            }
                        }
                    }
                    UpsertCount count = upsertPlayers(leagueCode, snapshots);
                    totalNew += count.newCount();
                    totalUpdated += count.updatedCount();
                }
            } catch (Exception e) {
                log.error("Error fetching league " + leagueCode, e);
                errorLeagues.add(leagueCode);
            }
        }
        tokenService.sincronizarTodos();
        if (totalNew > 0) {
            eventPublisher.publishEvent(new com.furbo.service.ranking.RankingDesactualizadoEvent());
        }
        return new PlayerFetchResult(totalNew, totalUpdated, errorLeagues);
    }

    public void fetchAndSavePlayers() {
        fetchAndSavePlayers(msg -> {});
    }

    private <T> T fetch(String url, Class<T> type) {
        for (int attempt = 0; attempt < 3; attempt++) {
            sleepQuietly(requestDelayMs); 
            try {
                return restTemplate.getForObject(url, type);
            } catch (org.springframework.web.client.HttpClientErrorException.TooManyRequests e) {
                sleepQuietly(rateLimitBackoffMs); 
            }
        }
        throw new IllegalStateException("Rate limit persistente en " + url);
    }

    private void sleepQuietly(long ms) {
        if (ms <= 0) return;
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); }
    }
}
