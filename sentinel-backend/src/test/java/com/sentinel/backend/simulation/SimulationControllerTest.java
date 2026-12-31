package com.sentinel.backend.simulation;

import com.sentinel.backend.web.GlobalExceptionHandler;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.simulation.ScenarioType;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SimulationControllerTest {

    private TransactionalSimulationService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(TransactionalSimulationService.class);
        SimulationController controller = new SimulationController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createSimulation_returns201() throws Exception {
        DeviceId deviceId = DeviceId.generate();
        Simulation created = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
        when(service.createSimulation(any())).thenReturn(created);

        String body = """
                {"deviceId":"%s","scenarioType":"NORMAL_OPERATION","intervalMillis":1000}
                """.formatted(deviceId);

        mockMvc.perform(post("/api/v1/simulations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.scenarioType").value("NORMAL_OPERATION"));
    }

    @Test
    void createSimulation_intervalBelowMinimum_returns400() throws Exception {
        String body = """
                {"deviceId":"%s","scenarioType":"NORMAL_OPERATION","intervalMillis":10}
                """.formatted(DeviceId.generate());

        mockMvc.perform(post("/api/v1/simulations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void start_returnsRunningStatus() throws Exception {
        DeviceId deviceId = DeviceId.generate();
        Simulation running = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
        running.start();
        SimulationId id = running.id();
        when(service.start(eq(id))).thenReturn(running);

        mockMvc.perform(post("/api/v1/simulations/" + id + "/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNNING"));
    }

    @Test
    void getSimulation_unknownId_returns404() throws Exception {
        SimulationId id = SimulationId.generate();
        when(service.getSimulation(eq(id))).thenThrow(new EntityNotFoundException("Simulation", id));

        mockMvc.perform(get("/api/v1/simulations/" + id))
                .andExpect(status().isNotFound());
    }
}
