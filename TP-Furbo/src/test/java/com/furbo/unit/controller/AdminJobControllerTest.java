package com.furbo.unit.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.adapter.dto.AdminJobsStatusDTO;
import com.furbo.controller.AdminJobController;
import com.furbo.controller.GlobalExceptionHandler;
import com.furbo.exceptions.ConflictException;
import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = {AdminJobController.class, GlobalExceptionHandler.class},
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = com.furbo.security.JwtAuthenticationFilter.class
    )
)
@AutoConfigureMockMvc(addFilters = false)
public class AdminJobControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AdminJobService adminJobService;

    @Test
    void getStatus_devuelve200() throws Exception {
        AdminJobsStatusDTO statusDTO = new AdminJobsStatusDTO(null, List.of());
        when(adminJobService.getStatus()).thenReturn(statusDTO);

        mockMvc.perform(get("/admin/jobs"))
                .andExpect(status().isOk());
    }

    @Test
    void playersSync_iniciaProceso_devuelve202() throws Exception {
        AdminJobDTO jobDTO = new AdminJobDTO(
            "123", JobType.PLAYERS_SYNC, "Actualizar jugadores", JobStatus.RUNNING,
            LocalDateTime.now(), null, List.of()
        );
        when(adminJobService.startJob(JobType.PLAYERS_SYNC)).thenReturn(jobDTO);

        mockMvc.perform(post("/admin/jobs/players-sync"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("123"))
                .andExpect(jsonPath("$.type").value("PLAYERS_SYNC"));
    }

    @Test
    void playersSync_cuandoHayProcesoEnCurso_devuelve409() throws Exception {
        when(adminJobService.startJob(any())).thenThrow(new ConflictException("Ya hay un proceso en curso"));

        mockMvc.perform(post("/admin/jobs/players-sync"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya hay un proceso en curso"));
    }

    @Test
    void footballData_iniciaProceso_devuelve202() throws Exception {
        AdminJobDTO jobDTO = new AdminJobDTO(
            "124", JobType.FOOTBALL_DATA, "Traer datos", JobStatus.RUNNING,
            LocalDateTime.now(), null, List.of()
        );
        when(adminJobService.startJob(JobType.FOOTBALL_DATA)).thenReturn(jobDTO);

        mockMvc.perform(post("/admin/jobs/football-data"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("124"));
    }

    @Test
    void whoscored_iniciaProceso_devuelve202() throws Exception {
        AdminJobDTO jobDTO = new AdminJobDTO(
            "125", JobType.WHOSCORED, "Scraping WhoScored", JobStatus.RUNNING,
            LocalDateTime.now(), null, List.of()
        );
        when(adminJobService.startJob(JobType.WHOSCORED)).thenReturn(jobDTO);

        mockMvc.perform(post("/admin/jobs/whoscored"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("125"));
    }

    @Test
    void whoscoredImport_iniciaProceso_devuelve202() throws Exception {
        AdminJobDTO jobDTO = new AdminJobDTO(
            "126", JobType.WHOSCORED_IMPORT, "Importar WhoScored", JobStatus.RUNNING,
            LocalDateTime.now(), null, List.of()
        );
        when(adminJobService.startJob(JobType.WHOSCORED_IMPORT)).thenReturn(jobDTO);

        mockMvc.perform(post("/admin/jobs/whoscored-import"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("126"));
    }
}
