package com.hr.performance.config;

import com.hr.performance.entity.User;
import com.hr.performance.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Initialize default system data on application startup.
 * Creates a default admin account when the database has no admin@hr.local user,
 * ensuring the system is immediately usable after a fresh start.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        createDefaultAdmin();
    }

    private void createDefaultAdmin() {
        if (userRepository.existsByEmail("admin@hr.local")) {
            return;
        }
        User admin = new User();
        admin.setEmail("admin@hr.local");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setName("System Administrator");
        admin.setRole("ADMIN");
        admin.setIsActive(true);
        userRepository.save(admin);
    }
}
