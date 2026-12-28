package com.sentinelshare.controller;

import com.sentinelshare.auth.AuthService;
import com.sentinelshare.auth.UserAccount;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestParam("username") String username,
                                        @RequestParam("password") String password) {
        UserAccount user = authService.register(username, password);
        return Map.of("username", user.getUsername(), "role", user.getRole());
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestParam("username") String username,
                                     @RequestParam("password") String password,
                                     HttpServletRequest request) {
        UserAccount user = authService.authenticate(username, password);
        HttpSession session = request.getSession(true);
        request.changeSessionId(); // stops session fixation attacks
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
        session.setAttribute("role", user.getRole());
        return Map.of("username", user.getUsername(), "role", user.getRole());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession session) {
        session.invalidate();
        return Map.of("status", "LOGGED_OUT");
    }

    @GetMapping("/me")
    public Map<String, String> me(HttpSession session) {
        authService.requireUserId(session);
        return Map.of("username", (String) session.getAttribute("username"),
                "role", (String) session.getAttribute("role"));
    }
}
