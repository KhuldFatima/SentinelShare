package com.sentinelshare;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
        mockMvc.perform(get("/api/audit/logs").sessionAttr("role", "SENDER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/alerts").sessionAttr("role", "SENDER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/export/csv").sessionAttr("role", "SENDER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit/export/txt").sessionAttr("role", "SENDER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUserIsAllowed() throws Exception {
        mockMvc.perform(get("/api/audit/logs").sessionAttr("role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/audit/alerts").sessionAttr("role", "ADMIN"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/audit/export/csv").sessionAttr("role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("audit_logs.csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
                .andExpect(content().string(containsString("id,eventType,tokenRef,timestamp,actorInfo,details")));
        mockMvc.perform(get("/api/audit/export/txt").sessionAttr("role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("audit_logs.txt")))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/plain")))
                .andExpect(content().string(containsString("=== SentinelShare Audit Logs ===")));
    }
}