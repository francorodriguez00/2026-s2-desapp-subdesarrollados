package com.furbo.unit.controller;

import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.controller.PlayerLinkAdminController;
import com.furbo.adapter.dto.PlayerLinkSummaryDTO;
import com.furbo.service.admin.AdminJobService;
import com.furbo.service.matching.PlayerLinkAdminService;
import com.furbo.service.matching.PlayerLinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = {PlayerLinkAdminController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = com.furbo.security.JwtAuthenticationFilter.class
    )
)
@AutoConfigureMockMvc(addFilters = false)
class PlayerLinkAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlayerLinkService playerLinkService;

    @MockBean
    private PlayerLinkAdminService adminService;

    @MockBean
    private AdminJobService adminJobService;

    @Test
    void summary_returns200() throws Exception {
        PlayerLinkSummaryDTO summary = new PlayerLinkSummaryDTO(100L, 80L, 20L, 90L, 70L, 20L, 5L, 2L);
        when(playerLinkService.getSummary()).thenReturn(summary);

        mockMvc.perform(get("/admin/player-links/summary"))
                .andExpect(status().isOk());
    }
}
