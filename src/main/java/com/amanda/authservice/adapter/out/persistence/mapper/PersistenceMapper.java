package com.amanda.authservice.adapter.out.persistence.mapper;

import com.amanda.authservice.adapter.out.persistence.entity.PasswordResetTokenEntity;
import com.amanda.authservice.adapter.out.persistence.entity.RefreshTokenEntity;
import com.amanda.authservice.adapter.out.persistence.entity.UserEntity;
import com.amanda.authservice.domain.model.PasswordResetToken;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Mapeamento entre modelos de domínio e entities JPA. Vive no adapter de persistência
 * porque conhecer entities é uma responsabilidade de infraestrutura (fronteira hexagonal).
 */
@Component
public class PersistenceMapper {

    public UserEntity toEntity(User user) {
        UserEntity entity = new UserEntity();
        entity.setId(user.getId());
        entity.setEmail(user.getEmail());
        entity.setPasswordHash(user.getPasswordHash());
        entity.setName(user.getName());
        entity.setAvatarUrl(user.getAvatarUrl());
        entity.setEmailVerified(user.isEmailVerified());
        entity.setRole(user.getRole().name());
        entity.setCreatedAt(user.getCreatedAt());
        entity.setUpdatedAt(user.getUpdatedAt());
        return entity;
    }

    public User toDomain(UserEntity entity) {
        return User.builder()
                .id(entity.getId())
                .email(entity.getEmail())
                .passwordHash(entity.getPasswordHash())
                .name(entity.getName())
                .avatarUrl(entity.getAvatarUrl())
                .emailVerified(entity.isEmailVerified())
                .role(Role.valueOf(entity.getRole()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public RefreshTokenEntity toEntity(RefreshToken token) {
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setId(token.getId());
        entity.setUserId(token.getUserId());
        entity.setTokenHash(token.getTokenHash());
        entity.setExpiresAt(token.getExpiresAt());
        entity.setRevoked(token.isRevoked());
        entity.setCreatedAt(token.getCreatedAt());
        return entity;
    }

    public RefreshToken toDomain(RefreshTokenEntity entity) {
        return new RefreshToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.isRevoked(),
                entity.getCreatedAt()
        );
    }

    public PasswordResetTokenEntity toEntity(PasswordResetToken token) {
        PasswordResetTokenEntity entity = new PasswordResetTokenEntity();
        entity.setId(token.getId());
        entity.setUserId(token.getUserId());
        entity.setTokenHash(token.getTokenHash());
        entity.setExpiresAt(token.getExpiresAt());
        entity.setUsed(token.isUsed());
        entity.setCreatedAt(token.getCreatedAt());
        return entity;
    }

    public PasswordResetToken toDomain(PasswordResetTokenEntity entity) {
        return new PasswordResetToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.isUsed(),
                entity.getCreatedAt()
        );
    }
}
