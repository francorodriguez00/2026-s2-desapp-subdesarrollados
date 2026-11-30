package com.furbo.unit.controller;

import com.furbo.controller.PlayerController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.PlayerSeasonStatsRepository;
import com.furbo.service.ranking.RankingService;
import com.furbo.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = {PlayerController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
public class PlayerControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private PlayerRepository playerRepository;
    @MockBean private PlayerQuoteRepository playerQuoteRepository;
    @MockBean private PlayerSeasonStatsRepository playerSeasonStatsRepository;
    @MockBean private RankingService rankingService;

    @Nested
    class GetPlayers {
        @Test
        void getPlayers_sinFecha_usaRankingServiceYDevuelve200() throws Exception {
            when(rankingService.getVersion()).thenReturn("12345");
            when(rankingService.getCatalogPage(any(), any(), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            mockMvc.perform(get("/players"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("ETag"))
                    .andExpect(header().string("Cache-Control", "private, no-cache"));
        }

        @Test
        void getPlayers_conFecha_usaRepositoryYSinETag() throws Exception {
            when(playerRepository.findPlayersCatalog(anyString(), anyString(), anyString(), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            mockMvc.perform(get("/players").param("date", "2026-01-01T00:00:00"))
                    .andExpect(status().isOk())
                    .andExpect(header().doesNotExist("ETag"));
        }

        @Test
        void getPlayers_conIfNoneMatch_devuelve304() throws Exception {
            when(rankingService.getVersion()).thenReturn("12345");
            when(rankingService.getCatalogPage(any(), any(), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            // First request to establish ETag
            String etag = mockMvc.perform(get("/players"))
                    .andReturn().getResponse().getHeader("ETag");

            // Second request with If-None-Match
            mockMvc.perform(get("/players").header("If-None-Match", etag))
                    .andExpect(status().isNotModified());
        }
    }

    @Nested
    class GetRanking {
        @Test
        void getRanking_noEsCapturadoPorId_yDevuelve200() throws Exception {
            when(rankingService.getVersion()).thenReturn("12345");
            when(rankingService.getRanking(any(), any(), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(Collections.emptyList()));

            mockMvc.perform(get("/players/ranking"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("ETag"));
        }
    }

    @Nested
    class GetPlayerQuotes {
        @Test
        void getPlayerQuotes_jugadorExiste_devuelve200() throws Exception {
            when(playerRepository.existsById(1L)).thenReturn(true);
            when(playerQuoteRepository.findByPlayerIdAndDateRangeOrderByCalculatedAtAsc(eq(1L), any(), any()))
                    .thenReturn(Collections.emptyList());

            mockMvc.perform(get("/players/1/quotes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        void getPlayerQuotes_jugadorNoExiste_devuelve404() throws Exception {
            when(playerRepository.existsById(99L)).thenReturn(false);

            mockMvc.perform(get("/players/99/quotes"))
                    .andExpect(status().isNotFound());
        }

        @Test
        void getPlayerQuotes_fromMayorATo_devuelve422() throws Exception {
            when(playerRepository.existsById(1L)).thenReturn(true);

            mockMvc.perform(get("/players/1/quotes")
                            .param("from", "2026-12-31T00:00:00")
                            .param("to", "2026-01-01T00:00:00"))
                    .andExpect(status().isUnprocessableEntity());
        }
    }

    @Nested
    class GetPlayerStats {
        @Test
        void getPlayerStats_jugadorExiste_devuelve200() throws Exception {
            when(playerRepository.existsById(1L)).thenReturn(true);
            when(playerSeasonStatsRepository.findByPlayerIdOrderBySeasonIdDescMinsPlayedDesc(1L))
                    .thenReturn(Collections.emptyList());

            mockMvc.perform(get("/players/1/stats"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        void getPlayerStats_jugadorNoExiste_devuelve404() throws Exception {
            when(playerRepository.existsById(99L)).thenReturn(false);

            mockMvc.perform(get("/players/99/stats"))
                    .andExpect(status().isNotFound());
        }
    }
}
