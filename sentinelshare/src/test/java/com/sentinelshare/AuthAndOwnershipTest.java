package com.sentinelshare;

import com.sentinelshare.auth.AuthService;
import com.sentinelshare.auth.UserAccount;
import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.LinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "sentinelshare.storage-dir=target/test-uploads")
class AuthAndOwnershipTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private LinkService linkService;

    private void assertStatus(HttpStatus expected, Runnable action) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(expected, e.getStatusCode());
    }

    @Test
    void registeredSenderCanLogInAndPasswordIsHashed() {
        authService.register("Test_Sender", "Password123");
        UserAccount user = authService.authenticate("test_sender", "Password123");
        assertEquals("SENDER", user.getRole());
        assertNotEquals("Password123", user.getPasswordHash());
    }

    @Test
    void wrongPasswordAndUnknownUserAreRefused() {
        authService.register("wrong_case", "Password123");
        assertStatus(HttpStatus.UNAUTHORIZED, () -> authService.authenticate("wrong_case", "Password124"));
        assertStatus(HttpStatus.UNAUTHORIZED, () -> authService.authenticate("nobody_here", "Password123"));
    }

    @Test
    void invalidDuplicateAndAdminRegistrationsAreRefused() {
        authService.register("taken_name", "Password123");
        assertStatus(HttpStatus.CONFLICT, () -> authService.register("TAKEN_NAME", "Password123"));
        assertStatus(HttpStatus.CONFLICT, () -> authService.register("admin", "Password123"));
        assertStatus(HttpStatus.BAD_REQUEST, () -> authService.register("ab", "Password123"));
        assertStatus(HttpStatus.BAD_REQUEST, () -> authService.register("short_pass", "1234567"));
    }

    @Test
    void eachUserSeesOnlyTheirOwnLinks() throws Exception {
        FileRecord first = linkService.create("a.txt", "a".getBytes(), null, 2, 1, 501L);
        FileRecord second = linkService.create("b.txt", "b".getBytes(), null, 2, 1, 502L);

        assertEquals(1, linkService.listFor(501L).size());
        assertEquals(first.getClaimToken(), linkService.listFor(501L).get(0).token());
        assertEquals(1, linkService.listFor(502L).size());
        assertEquals(second.getClaimToken(), linkService.listFor(502L).get(0).token());
    }

    @Test
    void correctFilePasswordReturnsTheOriginalFile() throws Exception {
        FileRecord record = linkService.create("c.txt", "hello".getBytes(), "secret123", 2, 1, 503L);
        assertArrayEquals("hello".getBytes(),
                linkService.download(record.getClaimToken(), "secret123").data());
    }
}
