package com.amanda.authservice.adapter.out.persistence.adapter;

import com.amanda.authservice.adapter.out.persistence.mapper.PersistenceMapper;
import com.amanda.authservice.adapter.out.persistence.repository.JpaRefreshTokenRepository;
import com.amanda.authservice.domain.model.RefreshToken;
import com.amanda.authservice.domain.port.out.RefreshTokenRepositoryPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final JpaRefreshTokenRepository jpaRepository;
    private final PersistenceMapper mapper;

    public RefreshTokenRepositoryAdapter(JpaRefreshTokenRepository jpaRepository, PersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        var entity = mapper.toEntity(token);
        var saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void revokeAllByUserId(UUID userId) {
        jpaRepository.revokeAllByUserId(userId);
    }
}
