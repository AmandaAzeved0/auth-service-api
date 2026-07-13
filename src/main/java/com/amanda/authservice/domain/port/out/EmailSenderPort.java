package com.amanda.authservice.domain.port.out;

public interface EmailSenderPort {
    void sendPasswordResetEmail(String to, String resetToken);
}
