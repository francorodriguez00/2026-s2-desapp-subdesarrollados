package com.furbo.unit.controller;

import com.furbo.controller.PlayerController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.service.PlayerService;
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

    @MockBean private PlayerService playerService;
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
        void getPlayers_conFecha_usaServiceYSinETag() throws Exception {
            when(playerService.getPlayersCatalog(anyString(), anyString(), anyString(), any(), any(Pageable.class)))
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

            String etag = mockMvc.perform(get("/players"))
                    .andReturn().getResponse().getHeader("ETag");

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
        void getPlayerQuotes_sinParametros_devuelve200() throws Exception {
            when(playerService.getPlayerQuotes(eq(1L), eq(null), eq(null)))
                    .thenReturn(Collections.emptyList());

            mockMvc.perform(get("/players/1/quotes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }
    }

    @Nested
    class ErrorHandling {
        @Test
        void rutaInexistente_devuelve404YNo403() throws Exception {
            mockMvc.perform(get("/ruta/que/no/existe/12345"))
                    .andExpect(status().isNotFound());
        }

        @Test
        void excepcionNoControlada_devuelve500ConErrorResponseDTO() throws Exception {
            when(playerService.getPlayer(1L)).thenThrow(new RuntimeException("Error inesperado"));

            mockMvc.perform(get("/players/1"))
                    .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(jsonPath("$.message").value("Error interno del servidor"));
        }
    }
}
