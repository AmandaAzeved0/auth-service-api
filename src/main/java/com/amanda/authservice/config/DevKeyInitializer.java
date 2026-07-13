package com.amanda.authservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Map;

/**
 * Auto-generates an RSA keypair for local dev when JWT_PRIVATE_KEY / JWT_PUBLIC_KEY
 * are not set. Activated only when the "dev" profile is active.
 */
public class DevKeyInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(DevKeyInitializer.class);

    @Override
    public void initialize(ConfigurableApplicationContext ctx) {
        String existingPrivate = ctx.getEnvironment().getProperty("JWT_PRIVATE_KEY", "");
        if (!existingPrivate.isBlank()) {
            return;
        }

        try {
            log.warn("[DEV] JWT_PRIVATE_KEY not set — generating ephemeral RSA keypair for local development");
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            KeyPair pair = gen.generateKeyPair();

            String privateKeyPem = "-----BEGIN PRIVATE KEY-----\n"
                    + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(pair.getPrivate().getEncoded())
                    + "\n-----END PRIVATE KEY-----";
            String publicKeyPem = "-----BEGIN PUBLIC KEY-----\n"
                    + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(pair.getPublic().getEncoded())
                    + "\n-----END PUBLIC KEY-----";

            ctx.getEnvironment().getPropertySources().addFirst(
                    new MapPropertySource("devGeneratedJwtKeys", Map.of(
                            "JWT_PRIVATE_KEY", privateKeyPem,
                            "JWT_PUBLIC_KEY", publicKeyPem
                    ))
            );
            log.warn("[DEV] Ephemeral RSA keypair generated. All tokens will be invalidated on restart.");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate dev RSA keypair", e);
        }
    }
}
