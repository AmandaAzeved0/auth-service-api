package com.amanda.authservice;

import com.amanda.authservice.config.DevKeyInitializer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AuthServiceApplication.class);
        app.addInitializers(new DevKeyInitializer());
        app.run(args);
    }
}
