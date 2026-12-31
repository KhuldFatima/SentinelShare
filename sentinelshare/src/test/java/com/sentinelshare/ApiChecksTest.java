package com.sentinelshare;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ApiChecksTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private MockHttpSession login() throws Exception {
        String name = "u" + UUID.randomUUID().toString().substring(0, 8);
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/register").param("username", name).param("password", "Password123"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").param("username", name).param("password", "Password123")
                .session(session)).andExpect(status().isOk());
        return session;
    }

    private MockMultipartFile file(int bytes) {
        return new MockMultipartFile("file", "a.txt", "text/plain", new byte[bytes]);
    }

    @Test
    void unauthenticatedRequestsAreRefused() throws Exception {
        mvc.perform(multipart("/api/files/upload").file(file(5))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/files/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/files/anything/destroy")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidatesTheSession() throws Exception {
        MockHttpSession session = login();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isOk());
        assertTrue(session.isInvalid());
    }

    @Test
    void invalidUploadsAreRejectedWithAMessage() throws Exception {
        MockHttpSession session = login();
        mvc.perform(multipart("/api/files/upload").file(file(0)).session(session))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("File is empty"));
        mvc.perform(multipart("/api/files/upload").file(file(10 * 1024 * 1024 + 1)).session(session))
                .andExpect(status().is(413));
        String[][] settings = {{"expiryHours", "0"}, {"expiryHours", "169"},
                {"maxDownloads", "0"}, {"maxDownloads", "101"}};
        for (String[] s : settings) {
            mvc.perform(multipart("/api/files/upload").file(file(5)).param(s[0], s[1]).session(session))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void validUploadWithoutFilePasswordIsAccepted() throws Exception {
        mvc.perform(multipart("/api/files/upload").file(file(10 * 1024 * 1024)).session(login()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").exists());
    }
}
