package com.hoanganh.baitap9.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.hoanganh.baitap9.entity.User;
import com.hoanganh.baitap9.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String email = (username == null) ? "" : username.trim();
        User u = userRepository.findByEmailWithRole(email)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản với email: " + email));

        String rawRole;
        if (u.getRole() != null && u.getRole().getName() != null && !u.getRole().getName().isBlank()) {
            rawRole = u.getRole().getName().trim();
        } else if (u.getRoleid() == 1) {
            rawRole = "ADMIN";
        } else if (u.getRoleid() == 2) {
            rawRole = "MANAGER";
        } else {
            rawRole = "USER";
        }

        String roleWithoutPrefix = rawRole.startsWith("ROLE_") ? rawRole.substring(5) : rawRole;

        return org.springframework.security.core.userdetails.User
                .withUsername(u.getEmail())
                .password(u.getPassword())
                .roles(roleWithoutPrefix)
                .disabled(!u.isEnabled())
                .build();
    }
}
