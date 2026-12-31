package com.sentinel.backend.health;

import com.sentinel.backend.web.GlobalExceptionHandler;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.health.DeviceHealth;
import com.sentinel.core.health.DeviceMonitoringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthControllerTest {

    private DeviceMonitoringService monitoringService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        monitoringService = mock(DeviceMonitoringService.class);
        HealthController controller = new HealthController(monitoringService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getDeviceHealth_returnsScoreAndFactors() throws Exception {
        DeviceId deviceId = DeviceId.generate();
        DeviceHealth health = new DeviceHealth(deviceId, 85, List.of(
                new DeviceHealth.HealthFactor("Connectivity", 40, 40, "Device is online")));
        when(monitoringService.getDeviceHealth(eq(deviceId), any())).thenReturn(health);

        mockMvc.perform(get("/api/v1/devices/" + deviceId + "/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(85))
                .andExpect(jsonPath("$.factors[0].name").value("Connectivity"));
    }

    @Test
    void getDeviceHealth_unknownDevice_returns404() throws Exception {
        DeviceId deviceId = DeviceId.generate();
        when(monitoringService.getDeviceHealth(eq(deviceId), any())).thenThrow(new EntityNotFoundException("Device", deviceId));

        mockMvc.perform(get("/api/v1/devices/" + deviceId + "/health"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFleetSummary_withNoDevices_returnsZeroes() throws Exception {
        when(monitoringService.getFleetHealth(any())).thenReturn(List.of());
        when(monitoringService.getFleetStatusCounts()).thenReturn(new DeviceMonitoringService.FleetStatusCounts(0, 0, 0, 0));

        mockMvc.perform(get("/api/v1/fleet/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActiveDevices").value(0))
                .andExpect(jsonPath("$.averageHealthScore").value(0.0));
    }

    @Test
    void getFleetSummary_computesAverageFromRealHealthScores() throws Exception {
        DeviceHealth healthy = new DeviceHealth(DeviceId.generate(), 100, List.of());
        DeviceHealth unhealthy = new DeviceHealth(DeviceId.generate(), 50, List.of());
        when(monitoringService.getFleetHealth(any())).thenReturn(List.of(healthy, unhealthy));
        when(monitoringService.getFleetStatusCounts()).thenReturn(new DeviceMonitoringService.FleetStatusCounts(2, 1, 1, 0));

        mockMvc.perform(get("/api/v1/fleet/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageHealthScore").value(75.0))
                .andExpect(jsonPath("$.onlineCount").value(1))
                .andExpect(jsonPath("$.offlineCount").value(1));
    }
}
