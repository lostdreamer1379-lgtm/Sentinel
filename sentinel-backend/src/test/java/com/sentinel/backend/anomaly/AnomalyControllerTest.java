package com.sentinel.backend.anomaly;

import com.sentinel.backend.web.GlobalExceptionHandler;
import com.sentinel.core.anomaly.AnomalyRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AnomalyControllerTest {

    private AnomalyQueryService service;
    private AnomalyHistoryMaintenanceService historyMaintenanceService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(AnomalyQueryService.class);
        historyMaintenanceService = mock(AnomalyHistoryMaintenanceService.class);
        AnomalyController controller = new AnomalyController(service, historyMaintenanceService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void updateRule_changesTheRequestedRuleState() throws Exception {
        when(service.updateRule(AnomalyRule.SPIKE, false))
                .thenReturn(new AnomalyRuleResponse(AnomalyRule.SPIKE, false, Map.of()));

        mockMvc.perform(put("/api/v1/anomaly-rules/SPIKE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rule").value("SPIKE"))
                .andExpect(jsonPath("$.enabled").value(false));

        verify(service).updateRule(AnomalyRule.SPIKE, false);
    }

    @Test
    void clearAnomalyHistory_deletesHistoryAndReturnsNoContent() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/anomalies/history"))
                .andExpect(status().isNoContent());

        verify(historyMaintenanceService).clearAll();
    }
}
