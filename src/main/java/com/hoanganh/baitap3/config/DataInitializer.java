package com.hoanganh.baitap3.config;

import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.hoanganh.baitap3.entity.Role;
import com.hoanganh.baitap3.entity.User;
import com.hoanganh.baitap3.repository.RoleRepository;
import com.hoanganh.baitap3.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(
            RoleRepository roles,
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${ADMIN_EMAIL:admin@videohub.vn}") String adminEmail,
            @Value("${ADMIN_PASSWORD:123456}") String adminPassword) {
        return args -> {
            Role userRole = roles.findByNameIgnoreCase("ROLE_USER")
                    .orElseGet(() -> roles.save(new Role("ROLE_USER")));
            Role managerRole = roles.findByNameIgnoreCase("ROLE_MANAGER")
                    .orElseGet(() -> roles.save(new Role("ROLE_MANAGER")));
            Role adminRole = roles.findByNameIgnoreCase("ROLE_ADMIN")
                    .orElseGet(() -> roles.save(new Role("ROLE_ADMIN")));

            for (User u : users.findAll()) {
                boolean changed = false;
                if (u.getRole() == null) {
                    Role mapped = switch (u.getRoleid()) {
                        case 1 -> adminRole;
                        case 2 -> managerRole;
                        default -> userRole;
                    };
                    u.setRole(mapped);
                    changed = true;
                }
                String pwd = u.getPassword();
                if (pwd != null && !pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$")) {
                    u.setPassword(encoder.encode(pwd));
                    changed = true;
                }
                if (changed) {
                    users.save(u);
                }
            }

            if (!users.existsByEmailIgnoreCase(adminEmail)) {
                String adminUsername = users.existsByUsername("admin") ? "admin_security" : "admin";
                User admin = User.builder()
                        .username(adminUsername)
                        .email(adminEmail.toLowerCase())
                        .fullname("System Administrator")
                        .password(encoder.encode(adminPassword))
                        .roleid(1)
                        .role(adminRole)
                        .status(1)
                        .createddate(new Date())
                        .build();
                users.save(admin);
            }
        };
    }
}
