package com.amanda.authservice.domain.port.in;

import com.amanda.authservice.domain.model.User;

public interface RegisterUserUseCase {
    User register(String name, String email, String password);
}
