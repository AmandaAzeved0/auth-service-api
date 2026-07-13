package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.UserAlreadyExistsException;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.in.RegisterUserUseCase;
import com.amanda.authservice.domain.port.out.PasswordEncoderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class RegisterUserService implements RegisterUserUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordEncoderPort passwordEncoder;

    public RegisterUserService(UserRepositoryPort userRepository, PasswordEncoderPort passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User register(String name, String email, String password) {
        String normalizedEmail = email.toLowerCase().trim();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new UserAlreadyExistsException(normalizedEmail);
        }

        User user = new User();
        user.setName(name);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setEmailVerified(false);
        user.setRole(Role.USER);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        return userRepository.save(user);
    }
}
