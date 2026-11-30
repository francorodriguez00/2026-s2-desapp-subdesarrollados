package com.furbo.unit.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.adapter.dto.*;
import com.furbo.controller.AdminMetricsController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.service.metrics.AdminMetricsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = {AdminMetricsController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = com.furbo.security.JwtAuthenticationFilter.class
    )
)
@AutoConfigureMockMvc(addFilters = false)
public class AdminMetricsControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AdminMetricsService adminMetricsService;

    @Test
    void getMetrics_conDiasValidos_devuelve200() throws Exception {
        AdminMetricsDTO metricsDTO = new AdminMetricsDTO(
            LocalDateTime.now(), LocalDateTime.now(), 1000,
            new TechnicalMetricsDTO(10, 0, 0, 0, 0, 10.0, 20.0, 30.0, List.of(), List.of()),
            new BusinessMetricsDTO(
                new UsersMetricsDTO(5, 3, 1, BigDecimal.TEN),
                new MarketMetricsDTO(7, 10, BigDecimal.TEN, 2, BigDecimal.ONE, 1, 1, List.of()),
                new TokensMetricsDTO(10, 1000, 900, 100, 10.0),
                new QuotesMetricsDTO("STRATEGY", 1, LocalDateTime.now(), 10, 10, 0)
            ),
            List.of()
        );

        when(adminMetricsService.getMetrics(anyInt())).thenReturn(metricsDTO);

        mockMvc.perform(get("/admin/metrics").param("days", "7"))
                .andExpect(status().isOk());
    }

    @Test
    void getMetrics_conDiasFueraDeRango_devuelve400() throws Exception {
        mockMvc.perform(get("/admin/metrics").param("days", "0"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/admin/metrics").param("days", "400"))
                .andExpect(status().isBadRequest());
    }
}
