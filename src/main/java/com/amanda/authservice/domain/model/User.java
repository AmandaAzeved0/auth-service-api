package com.amanda.authservice.domain.model;

import java.time.Instant;
import java.util.UUID;

public class User {

    private UUID id;
    private String email;
    private String passwordHash;
    private String name;
    private String avatarUrl;
    private boolean emailVerified;
    private Role role;
    private Instant createdAt;
    private Instant updatedAt;

    public User() {
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Construção fluente do User (substitui o antigo construtor de 9 parâmetros). */
    public static class Builder {
        private final User user = new User();

        public Builder id(UUID id) { user.id = id; return this; }
        public Builder email(String email) { user.email = email; return this; }
        public Builder passwordHash(String passwordHash) { user.passwordHash = passwordHash; return this; }
        public Builder name(String name) { user.name = name; return this; }
        public Builder avatarUrl(String avatarUrl) { user.avatarUrl = avatarUrl; return this; }
        public Builder emailVerified(boolean emailVerified) { user.emailVerified = emailVerified; return this; }
        public Builder role(Role role) { user.role = role; return this; }
        public Builder createdAt(Instant createdAt) { user.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { user.updatedAt = updatedAt; return this; }

        public User build() { return user; }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
