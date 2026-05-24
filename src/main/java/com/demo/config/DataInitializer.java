package com.demo.config;

import com.demo.entity.User;
import com.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Seeds an admin and a regular user on startup.
 * In production, remove this and manage users via your admin UI / migration scripts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            var admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("Admin@1234"));
            admin.setRoles(Set.of("ROLE_ADMIN", "ROLE_USER"));
            userRepository.save(admin);
            log.info("✅ Seeded admin user");
        }

        if (!userRepository.existsByUsername("alice")) {
            var alice = new User();
            alice.setUsername("alice");
            alice.setPassword(passwordEncoder.encode("Alice@1234"));
            alice.setRoles(Set.of("ROLE_USER"));
            userRepository.save(alice);
            log.info("✅ Seeded user: alice");
        }

        if (!userRepository.existsByUsername("bob")) {
            var bob = new User();
            bob.setUsername("bob");
            bob.setPassword(passwordEncoder.encode("Bob@12345"));
            bob.setRoles(Set.of("ROLE_USER"));
            userRepository.save(bob);
            log.info("✅ Seeded user: bob");
        }
    }
}
