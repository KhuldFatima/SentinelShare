package com.sentinelshare.auth;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final UserAccountRepository repository;
    private final PasswordService passwordService;

    public AuthService(UserAccountRepository repository,
                       PasswordService passwordService,
                       @Value("${sentinelshare.admin-password:}") String adminPassword) {
        this.repository = repository;
        this.passwordService = passwordService;
        // The admin account exists only if a password was configured
        if (!adminPassword.isBlank() && repository.findByUsername("admin").isEmpty()) {
            save("admin", adminPassword, "ADMIN");
        }
    }

    public UserAccount register(String username, String password) {
        String name = username.trim().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{3,30}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username: 3-30 letters, digits or _");
        }
        if (password.length() < 8 || password.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password: 8-128 characters");
        }
        if (name.equals("admin") || repository.findByUsername(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username not available");
        }
        return save(name, password, "SENDER"); // nobody can register as admin
    }

    public UserAccount authenticate(String username, String password) {
        UserAccount user = repository.findByUsername(username.trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null || !passwordService.verifyPassword(password,
                user.getPasswordSalt(), user.getPasswordHash())) {
            // Same message for both cases, so attackers cannot tell which was wrong
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
        }
        return user;
    }

    public Long requireUserId(HttpSession session) {
        Object id = session.getAttribute("userId");
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
        }
        return (Long) id;
    }

    private UserAccount save(String username, String password, String role) {
        String salt = passwordService.generateSalt();
        return repository.save(new UserAccount(username, salt,
                passwordService.hashPassword(password, salt), role));
    }
}
