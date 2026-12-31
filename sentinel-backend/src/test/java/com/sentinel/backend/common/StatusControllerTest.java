package com.sentinel.backend.common;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatusControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StatusController()).build();

    @Test
    void returnsProductStatus() throws Exception {
        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.product").value("Sentinel"))
                .andExpect(jsonPath("$.phase").value("Phase 8 — Final Audit, Testing, Documentation and Release"))
                .andExpect(jsonPath("$.serverTime").exists());
    }
}
