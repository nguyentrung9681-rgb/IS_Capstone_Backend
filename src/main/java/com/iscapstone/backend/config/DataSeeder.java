package com.iscapstone.backend.config;

import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUserIfAbsent("admin@dronedss.local", "Admin@123", "System Administrator", Role.ADMIN);
        seedUserIfAbsent("manager@dronedss.local", "Manager@123", "Operations Manager", Role.MANAGER);
        seedUserIfAbsent("customer@dronedss.local", "Customer@123", "Sample Customer", Role.CUSTOMER);
    }

    private void seedUserIfAbsent(String email, String rawPassword, String fullName, Role role) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName)
                .role(role)
                .status(AccountStatus.ACTIVE)
                .build();
        userRepository.save(user);
        log.info("Seeded default {} account: {}", role, email);
    }
}
