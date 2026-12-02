package com.furbo.unit.controller;

import com.furbo.controller.HomeController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.service.home.WeeklyTrendsService;
import com.furbo.service.home.MarketMoversService;
import com.furbo.security.JwtAuthenticationFilter;
import com.furbo.adapter.dto.WeeklyTrendsDTO;
import com.furbo.adapter.dto.MarketMoversDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = {HomeController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WeeklyTrendsService weeklyTrendsService;

    @MockBean
    private MarketMoversService marketMoversService;

    @Test
    void getTrends_returns200AndDTO() throws Exception {
        when(weeklyTrendsService.getTrends()).thenReturn(
                new WeeklyTrendsDTO(LocalDateTime.now(), 7, Collections.emptyList(), Collections.emptyList())
        );

        mockMvc.perform(get("/home/trends"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceDays").value(7))
                .andExpect(jsonPath("$.risers").isArray())
                .andExpect(jsonPath("$.fallers").isArray());
    }

    @Test
    void getMarket_returns200AndDTO() throws Exception {
        when(marketMoversService.getMarket(anyString())).thenReturn(
                new MarketMoversDTO(LocalDateTime.now(), BigDecimal.valueOf(5), 7, Collections.emptyList(), Collections.emptyList())
        );

        mockMvc.perform(get("/home/market").principal(() -> "user@furbo.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodDays").value(7))
                .andExpect(jsonPath("$.opportunities").isArray())
                .andExpect(jsonPath("$.mostTraded").isArray());
    }
}
