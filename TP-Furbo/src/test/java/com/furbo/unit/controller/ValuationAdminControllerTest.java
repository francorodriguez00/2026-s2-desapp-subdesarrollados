package com.furbo.unit.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.controller.ValuationAdminController;
import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;
import com.furbo.service.QuotationService;
import com.furbo.config.StrategyConfigValidator;
import com.furbo.service.admin.AdminJobService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = {ValuationAdminController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = com.furbo.security.JwtAuthenticationFilter.class
    )
)
@AutoConfigureMockMvc(addFilters = false)
class ValuationAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private QuotationService quotationService;

    @MockBean
    private StrategyConfigValidator validator;

    @MockBean
    private AdminJobService adminJobService;

    @Test
    void listStrategies_returns200() throws Exception {
        when(quotationService.listAllConfigs()).thenReturn(List.of());

        mockMvc.perform(get("/valuation/strategies"))
                .andExpect(status().isOk());
    }

    @Test
    void recalculate_returnsAccepted() throws Exception {
        AdminJobDTO job = new AdminJobDTO("1", JobType.RECALCULATE, "Recalcular", JobStatus.RUNNING, LocalDateTime.now(), null, List.of());
        when(adminJobService.startJob(JobType.RECALCULATE)).thenReturn(job);

        mockMvc.perform(post("/valuation/recalculate"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("1"));
    }

    @Test
    void activate_withoutVersion_returns200() throws Exception {
        mockMvc.perform(put("/valuation/active")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"strategyCode\": \"CONSISTENCY\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void activate_withVersion_returns200() throws Exception {
        mockMvc.perform(put("/valuation/active")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"strategyCode\": \"CONSISTENCY\", \"version\": 1}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateStrategy_returns200() throws Exception {
        mockMvc.perform(put("/valuation/strategies/CONSISTENCY")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateStrategy_validationFails_returns422() throws Exception {
        org.mockito.Mockito.doThrow(new com.furbo.exceptions.BusinessRuleException("Invalid")).when(validator).validate(any());

        mockMvc.perform(put("/valuation/strategies/CONSISTENCY")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isUnprocessableEntity());
    }
}
