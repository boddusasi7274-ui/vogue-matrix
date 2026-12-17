package com.clothesbrand.service;

import com.clothesbrand.entity.User;
import com.clothesbrand.repository.UserRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomUserDetailsService(UserRepository userRepository, @Lazy PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.trim().isEmpty()) {
            throw new UsernameNotFoundException("Username or email cannot be empty.");
        }

        String trimmed = username.trim();

        // 1. Single Built-in Administrator (admin / admin123 with ROLE_ADMIN)
        if ("admin".equalsIgnoreCase(trimmed)) {
            return org.springframework.security.core.userdetails.User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")))
                    .build();
        }

        // 2. Built-in Demo User Account (user / user123 with ROLE_USER)
        if ("user".equalsIgnoreCase(trimmed)) {
            return org.springframework.security.core.userdetails.User.builder()
                    .username("user")
                    .password(passwordEncoder.encode("user123"))
                    .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                    .build();
        }

        // 3. Database-backed Customer lookup from UserRepository by email or username
        Optional<User> dbUser = userRepository.findByEmail(trimmed);
        if (dbUser.isEmpty()) {
            dbUser = userRepository.findAll().stream()
                    .filter(u -> u.getName() != null && u.getName().equalsIgnoreCase(trimmed))
                    .findFirst();
        }

        if (dbUser.isPresent()) {
            User u = dbUser.get();
            // Customers receive ROLE_USER
            String role = (u.getRole() != null && u.getRole().equalsIgnoreCase("ADMIN")) ? "ADMIN" : "USER";
            String pwd = u.getPassword();
            if (pwd == null || (!pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$"))) {
                pwd = passwordEncoder.encode(pwd != null ? pwd : "user123");
            }

            return org.springframework.security.core.userdetails.User.builder()
                    .username(u.getEmail() != null ? u.getEmail() : u.getName())
                    .password(pwd)
                    .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)))
                    .build();
        }

        throw new UsernameNotFoundException("User not found with identifier: " + trimmed);
    }
}
