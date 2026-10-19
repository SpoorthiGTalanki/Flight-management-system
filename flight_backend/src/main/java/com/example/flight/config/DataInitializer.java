package com.example.flight.config;

import com.example.flight.entity.User;
import com.example.flight.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;

@Configuration
public class DataInitializer {

    @Value("${admin.default.email:admin@meridian.com}")
    private String adminEmail;

    @Value("${admin.default.password:Admin@123}")
    private String adminPassword;

    @Value("${admin.default.first-name:System}")
    private String adminFirstName;

    @Value("${admin.default.last-name:Admin}")
    private String adminLastName;

    @Bean
    CommandLineRunner initializeAdmin(UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            User admin = userRepository.findByEmail(adminEmail)
                    .orElseGet(User::new);

            admin.setEmail(adminEmail);
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setFirstName(adminFirstName);
            admin.setLastName(adminLastName);
            admin.setRole("ADMIN");
            admin.setEmailVerified(true);

            userRepository.save(admin);

            System.out.println("=================================");
            System.out.println("Meridian Admin account initialized");
            System.out.println("Email: " + adminEmail);
            System.out.println("=================================");
        };
    }
}
