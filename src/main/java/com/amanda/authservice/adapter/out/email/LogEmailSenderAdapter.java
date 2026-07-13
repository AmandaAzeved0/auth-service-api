package com.amanda.authservice.adapter.out.email;

import com.amanda.authservice.domain.port.out.EmailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogEmailSenderAdapter implements EmailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(LogEmailSenderAdapter.class);

    @Override
    public void sendPasswordResetEmail(String to, String resetToken) {
        log.info("=== PASSWORD RESET EMAIL ===");
        log.info("To: {}", to);
        log.info("Reset link: https://app.example.com/reset?token={}", resetToken);
        log.info("============================");
    }
}
