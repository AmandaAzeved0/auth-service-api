package com.amanda.authservice.adapter.out.persistence.adapter;

import com.amanda.authservice.adapter.out.persistence.mapper.PersistenceMapper;
import com.amanda.authservice.adapter.out.persistence.repository.JpaPasswordResetTokenRepository;
import com.amanda.authservice.domain.model.PasswordResetToken;
import com.amanda.authservice.domain.port.out.PasswordResetTokenRepositoryPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepositoryPort {

    private final JpaPasswordResetTokenRepository jpaRepository;
    private final PersistenceMapper mapper;

    public PasswordResetTokenRepositoryAdapter(JpaPasswordResetTokenRepository jpaRepository, PersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        var entity = mapper.toEntity(token);
        var saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void revokeAllByUserId(UUID userId) {
        jpaRepository.revokeAllByUserId(userId);
    }
}
