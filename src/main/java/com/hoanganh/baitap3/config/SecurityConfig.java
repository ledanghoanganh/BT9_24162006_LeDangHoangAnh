package com.hoanganh.baitap3.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import com.hoanganh.baitap3.entity.User;
import com.hoanganh.baitap3.repository.UserRepository;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            HttpSession session = request.getSession(true);
            User user = userRepository.findByEmailWithRole(authentication.getName()).orElse(null);
            if (user != null) {
                session.setAttribute("account", user);
                session.setAttribute("username", user.getUsername());
            }

            boolean isAdminOrManager = authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_MANAGER".equals(a.getAuthority()));

            if (isAdminOrManager) {
                response.sendRedirect(request.getContextPath() + "/admin/categories/searchpaginated");
            } else {
                response.sendRedirect(request.getContextPath() + "/home");
            }
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/home", "/login", "/register", "/verify-otp",
                    "/forgot-password", "/reset-password",
                    "/css/**", "/js/**", "/images/**", "/image",
                    "/video/detail", "/video/stream",
                    "/products", "/category/products", "/product/list",
                    "/error", "/access-denied", "/h2-console/**"
                ).permitAll()
                .requestMatchers("/admin/users/**", "/dashboard").hasRole("ADMIN")
                .requestMatchers("/admin/**", "/manager/**", "/views/admin/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/profile/**", "/video", "/video/upload", "/video/edit", "/video/update", "/video/delete").authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(authenticationSuccessHandler())
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"));

        return http.build();
    }
}
