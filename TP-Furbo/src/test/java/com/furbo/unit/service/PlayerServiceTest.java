package com.furbo.unit.service;

import com.furbo.adapter.dto.external.CompetitionTeamsDTO;
import com.furbo.adapter.dto.external.PlayerDTO;
import com.furbo.adapter.dto.external.TeamDTO;
import com.furbo.adapter.dto.external.TeamDetailDTO;
import com.furbo.model.Player;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.PlayerSeasonStatsRepository;
import com.furbo.service.PlayerService;
import com.furbo.service.SuperuserTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.client.RestTemplate;
import com.furbo.exceptions.InvalidFilterException;
import com.furbo.model.enums.League;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import com.furbo.exceptions.BusinessRuleException;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PlayerServiceTest {

    @Mock private PlayerRepository playerRepository;
    @Mock private PlayerQuoteRepository playerQuoteRepository;
    @Mock private PlayerSeasonStatsRepository playerSeasonStatsRepository;
    @Mock private RestTemplate restTemplate;
    @Mock private SuperuserTokenService tokenService;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    private PlayerService playerService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        playerService = new PlayerService(playerRepository, playerQuoteRepository, playerSeasonStatsRepository, restTemplate, tokenService, eventPublisher, 0, 0);
    }

    @Test
    void fetchAndSavePlayers_guardaJugadoresYAsignaTokens() {
        CompetitionTeamsDTO comp = new CompetitionTeamsDTO();
        TeamDTO team = new TeamDTO();
        team.setId(1L);
        comp.setTeams(List.of(team));

        TeamDetailDTO detail = new TeamDetailDTO();
        detail.setName("Team A");
        PlayerDTO p = new PlayerDTO();
        p.setId(10L);                 
        p.setName("Player A");
        detail.setSquad(List.of(p));

        when(restTemplate.getForObject(contains("/competitions/"), eq(CompetitionTeamsDTO.class)))
                .thenReturn(comp);
        when(restTemplate.getForObject(contains("/teams/1"), eq(TeamDetailDTO.class)))
                .thenReturn(detail);

        playerService.fetchAndSavePlayers();

        verify(playerRepository, atLeastOnce()).saveAll(anyList());
        verify(tokenService, atLeastOnce()).asignarTokens(any(Player.class));
    }

    @Test
    void fetchAndSavePlayers_conDetalleDeEquipoNulo_noAsignaTokens() {
        CompetitionTeamsDTO comp = new CompetitionTeamsDTO();
        TeamDTO team = new TeamDTO();
        team.setId(1L);
        comp.setTeams(List.of(team));
        
        when(restTemplate.getForObject(contains("/competitions/"), eq(CompetitionTeamsDTO.class)))
                .thenReturn(comp);
        when(restTemplate.getForObject(contains("/teams/1"), eq(TeamDetailDTO.class)))
                .thenReturn(null);

        playerService.fetchAndSavePlayers();

        verify(tokenService, never()).asignarTokens(any(Player.class));
        verify(tokenService).sincronizarTodos();
    }

    @Test
    void getPlayers_sinFiltros_delegaAlRepositorioYDevuelveLaPagina() {
        Player player = Player.builder().name("Messi").build();
        Pageable pageable = Pageable.unpaged();
        when(playerRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(player)));

        Page<Player> result = playerService.getPlayers(null, null, null, null, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("Messi", result.getContent().get(0).getName());
    }

    @Test
    void getPlayers_conLigaInvalida_lanzaExcepcionYNoConsultaElRepo() {
        InvalidFilterException ex = assertThrows(InvalidFilterException.class,
                () -> playerService.getPlayers("INVALID_LEAGUE", null, null, null, Pageable.unpaged()));

        assertEquals("La liga solicitada no existe", ex.getMessage());
        verifyNoInteractions(playerRepository);
    }

    @Test
    void getPlayers_conPosicionInvalida_lanzaExcepcionYNoConsultaElRepo() {
        InvalidFilterException ex = assertThrows(InvalidFilterException.class,
                () -> playerService.getPlayers(null, null, "INVALID_POSITION", null, Pageable.unpaged()));

        assertEquals("La posición solicitada no existe", ex.getMessage());
        verifyNoInteractions(playerRepository);
    }

    @Test
    void getPlayers_conCampoDeOrdenInvalido_lanzaExcepcionYNoConsultaElRepo() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("invalid_field"));

        InvalidFilterException ex = assertThrows(InvalidFilterException.class,
                () -> playerService.getPlayers(null, null, null, null, pageable));

        assertTrue(ex.getMessage().contains("invalid_field"));
        verifyNoInteractions(playerRepository);
    }

    @Test
    void getPlayers_conCampoDeOrdenValido_consultaElRepo() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("name"));
        when(playerRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(Page.empty());

        assertDoesNotThrow(() -> playerService.getPlayers(null, null, null, null, pageable));

        verify(playerRepository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void getPlayers_conFiltrosValidos_consultaElRepoConElMismoPageable() {
        Pageable pageable = PageRequest.of(2, 5);
        when(playerRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(Page.empty());

        // League.values()[0] evita adivinar qué strings acepta parse()
        String liga = League.values()[0].name();

        assertDoesNotThrow(() -> playerService.getPlayers(liga, "  Barcelona  ", null, null, pageable));

        verify(playerRepository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void getPlayer_found_returnsPlayer() {
        Player player = Player.builder().id(1L).name("Messi").build();
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));

        Player result = playerService.getPlayer(1L);
        assertEquals("Messi", result.getName());
    }

    @Test
    void getPlayer_notFound_throwsException() {
        when(playerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(com.furbo.exceptions.NotFoundException.class, () -> playerService.getPlayer(99L));
    }

    @Test
    void getPlayersCatalog_delegatesToRepository() {
        when(playerRepository.findPlayersCatalog(anyString(), anyString(), anyString(), any(), any()))
                .thenReturn(Page.empty());
        Page<?> page = playerService.getPlayersCatalog("PL", "FW", "Messi", null, Pageable.unpaged());
        assertNotNull(page);
    }

    @Test
    void getPlayerQuotes_fromAfterTo_throwsBusinessRuleException() {
        Player player = Player.builder().id(1L).build();
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));

        LocalDateTime from = LocalDateTime.now();
        LocalDateTime to = from.minusDays(1);

        assertThrows(BusinessRuleException.class, () -> playerService.getPlayerQuotes(1L, from, to));
    }

    @Test
    void getPlayerQuotes_validDates_returnsQuotes() {
        Player player = Player.builder().id(1L).build();
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerQuoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(eq(1L), any(), any()))
                .thenReturn(List.of());

        List<?> quotes = playerService.getPlayerQuotes(1L, null, null);
        assertNotNull(quotes);
    }

    @Test
    void getPlayerStats_returnsStats() {
        Player player = Player.builder().id(1L).build();
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player));
        when(playerSeasonStatsRepository.findByPlayerIdOrderBySeasonIdDescMinsPlayedDesc(1L))
                .thenReturn(List.of());

        List<?> stats = playerService.getPlayerStats(1L);
        assertNotNull(stats);
    }

    @Test
    void fetch_rateLimitPersistent_addsErrorLeague() {
        when(restTemplate.getForObject(anyString(), eq(CompetitionTeamsDTO.class)))
                .thenThrow(org.springframework.web.client.HttpClientErrorException.TooManyRequests.create(
                        org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", org.springframework.http.HttpHeaders.EMPTY, new byte[0], java.nio.charset.StandardCharsets.UTF_8
                ));

        PlayerService fastService = new PlayerService(
                playerRepository, playerQuoteRepository, playerSeasonStatsRepository,
                restTemplate, tokenService, eventPublisher, 0, 0
        );

        PlayerService.PlayerFetchResult result = fastService.fetchAndSavePlayers(msg -> {});
        assertFalse(result.errorLeagues().isEmpty());
    }
}
