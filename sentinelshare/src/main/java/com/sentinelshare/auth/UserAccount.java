package com.sentinelshare.auth;

import jakarta.persistence.*;

@Entity
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 30)
    private String username;

    private String passwordSalt;
    private String passwordHash;
    private String role; // "SENDER" or "ADMIN"

    protected UserAccount() { }

    public UserAccount(String username, String passwordSalt, String passwordHash, String role) {
        this.username = username;
        this.passwordSalt = passwordSalt;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordSalt() { return passwordSalt; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
}
