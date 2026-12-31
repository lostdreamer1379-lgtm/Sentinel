package com.sentinel.backend.device;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.backend.web.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-layer test using a Mockito mock of
 * {@link TransactionalDeviceManagementService} rather than a real one —
 * this keeps the test focused on HTTP concerns (status codes, JSON shape,
 * validation, exception translation) and independent of the database.
 * Domain orchestration logic itself is covered by
 * {@code DeviceManagementServiceTest} in sentinel-core, against a real
 * in-memory fake repository, with no mocking needed there at all.
 */
class DeviceControllerTest {

    private TransactionalDeviceManagementService service;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        service = mock(TransactionalDeviceManagementService.class);
        DeviceController controller = new DeviceController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerDevice_returns201WithDeviceBody() throws Exception {
        Device registered = Device.register("Gateway 1", "desc", DeviceType.GATEWAY, "Room A", Set.of("edge"));
        when(service.registerDevice(any())).thenReturn(registered);

        String requestBody = """
                {"name":"Gateway 1","description":"desc","deviceType":"GATEWAY","location":"Room A","tags":["edge"]}
                """;

        mockMvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Gateway 1"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.sensors").isArray());
    }

    @Test
    void registerDevice_blankName_returns400() throws Exception {
        String requestBody = """
                {"name":"","deviceType":"GATEWAY"}
                """;

        mockMvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerDevice_duplicateName_returns400WithDomainMessage() throws Exception {
        when(service.registerDevice(any())).thenThrow(new InvalidDomainStateException("A device named 'Gateway 1' already exists"));

        String requestBody = """
                {"name":"Gateway 1","deviceType":"GATEWAY"}
                """;

        mockMvc.perform(post("/api/v1/devices").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A device named 'Gateway 1' already exists"));
    }

    @Test
    void getDevice_unknownId_returns404() throws Exception {
        DeviceId id = DeviceId.generate();
        when(service.getDevice(eq(id))).thenThrow(new EntityNotFoundException("Device", id));

        mockMvc.perform(get("/api/v1/devices/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void listDevices_returnsJsonArray() throws Exception {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        when(service.listDevices()).thenReturn(java.util.List.of(device));

        mockMvc.perform(get("/api/v1/devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Gateway 1"));
    }

    @Test
    void archiveDevice_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/devices/" + DeviceId.generate()))
                .andExpect(status().isNoContent());

        verify(service).archiveDevice(any());
    }
}
