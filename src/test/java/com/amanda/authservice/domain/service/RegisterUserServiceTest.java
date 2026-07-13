package com.amanda.authservice.domain.service;

import com.amanda.authservice.domain.exception.UserAlreadyExistsException;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import com.amanda.authservice.domain.port.out.PasswordEncoderPort;
import com.amanda.authservice.domain.port.out.UserRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private PasswordEncoderPort passwordEncoder;

    @InjectMocks
    private RegisterUserService service;

    @Test
    void register_success() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password1!")).thenReturn("hashed");

        User saved = new User();
        saved.setId(UUID.randomUUID());
        saved.setEmail("john@example.com");
        saved.setName("John");
        saved.setPasswordHash("hashed");
        saved.setRole(Role.USER);
        saved.setEmailVerified(false);
        saved.setCreatedAt(Instant.now());
        saved.setUpdatedAt(Instant.now());
        when(userRepository.save(any())).thenReturn(saved);

        User result = service.register("John", "john@example.com", "Password1!");

        assertThat(result.getEmail()).isEqualTo("john@example.com");
        assertThat(result.getRole()).isEqualTo(Role.USER);
        assertThat(result.isEmailVerified()).isFalse();
        verify(passwordEncoder).encode("Password1!");
        verify(userRepository).save(any());
    }

    @Test
    void register_emailNormalized() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        User saved = new User();
        saved.setId(UUID.randomUUID());
        saved.setEmail("john@example.com");
        saved.setName("John");
        saved.setPasswordHash("hashed");
        saved.setRole(Role.USER);
        saved.setCreatedAt(Instant.now());
        saved.setUpdatedAt(Instant.now());
        when(userRepository.save(any())).thenReturn(saved);

        service.register("John", "  JOHN@EXAMPLE.COM  ", "Password1!");

        verify(userRepository).existsByEmail("john@example.com");
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("John", "john@example.com", "Password1!"))
                .isInstanceOf(UserAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }
}
