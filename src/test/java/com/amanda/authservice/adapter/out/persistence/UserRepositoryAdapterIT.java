package com.amanda.authservice.adapter.out.persistence;

import com.amanda.authservice.adapter.out.persistence.adapter.UserRepositoryAdapter;
import com.amanda.authservice.domain.model.Role;
import com.amanda.authservice.domain.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({UserRepositoryAdapter.class, com.amanda.authservice.adapter.out.persistence.mapper.PersistenceMapper.class})
class UserRepositoryAdapterIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("authservice")
            .withUsername("authservice")
            .withPassword("authservice-dev");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired
    private UserRepositoryAdapter userRepositoryAdapter;

    private User buildUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setName("John");
        user.setPasswordHash("hashed");
        user.setRole(Role.USER);
        user.setEmailVerified(false);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    @Test
    void save_andFindByEmail() {
        User user = buildUser("john@example.com");
        User saved = userRepositoryAdapter.save(user);

        assertThat(saved.getId()).isNotNull();

        Optional<User> found = userRepositoryAdapter.findByEmail("john@example.com");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("John");
        assertThat(found.get().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        Optional<User> found = userRepositoryAdapter.findById(java.util.UUID.randomUUID());
        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmail_trueAndFalse() {
        userRepositoryAdapter.save(buildUser("exists@example.com"));

        assertThat(userRepositoryAdapter.existsByEmail("exists@example.com")).isTrue();
        assertThat(userRepositoryAdapter.existsByEmail("notexists@example.com")).isFalse();
    }
}
