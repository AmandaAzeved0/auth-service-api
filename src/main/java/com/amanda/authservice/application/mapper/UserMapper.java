package com.amanda.authservice.application.mapper;

import com.amanda.authservice.application.dto.response.UserProfileResponse;
import com.amanda.authservice.domain.model.User;
import org.springframework.stereotype.Component;

/**
 * Mapeamento entre domínio e DTOs de resposta (concern de aplicação).
 * O mapeamento domínio<->entity JPA vive em adapter/out/persistence/mapper/PersistenceMapper.
 */
@Component
public class UserMapper {

    public UserProfileResponse toProfileResponse(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.isEmailVerified(),
                user.getAvatarUrl(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
