package com.sentinelshare;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AuditAccessTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void anonymousUserIsRejected() throws Exception {
        mockMvc.perform(get("/api/audit/logs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/audit/alerts")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/audit/export/csv")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/audit/export/txt")).andExpect(status().isUnauthorized());
    }

    @Test
    void ordinaryUserIsForbidden() throws Exception {
        mockMvc.perform(get("/api/audit/logs").header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/alerts").header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/export/csv").header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/export/txt").header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUserIsAllowed() throws Exception {
        mockMvc.perform(get("/api/audit/logs").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/audit/alerts").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/audit/export/csv").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/audit/export/txt").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk());
    }
}