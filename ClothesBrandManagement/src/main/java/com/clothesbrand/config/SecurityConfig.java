package com.clothesbrand.config;

import com.clothesbrand.entity.User;
import com.clothesbrand.repository.UserRepository;
import com.clothesbrand.service.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import jakarta.servlet.http.HttpSession;

import java.util.Collections;
import java.util.Optional;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(CustomUserDetailsService customUserDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(customUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String loginPortal = request.getParameter("loginPortal");
            if (loginPortal == null || loginPortal.isBlank()) {
                loginPortal = request.getParameter("portal");
            }
            if (loginPortal != null) {
                loginPortal = loginPortal.trim().toUpperCase();
            }

            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            boolean isUser = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_USER"));

            if ("CUSTOMER".equals(loginPortal) && isAdmin) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                response.sendRedirect("/login/customer?portalError");
                return;
            }

            if ("ADMIN".equals(loginPortal) && isUser && !isAdmin) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                response.sendRedirect("/login/admin?portalError");
                return;
            }

            if (isAdmin) {
                response.sendRedirect("/");
            } else {
                response.sendRedirect("/shop");
            }
        };
    }

    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            String loginPortal = request.getParameter("loginPortal");
            if (loginPortal == null || loginPortal.isBlank()) {
                loginPortal = request.getParameter("portal");
            }

            if ("ADMIN".equalsIgnoreCase(loginPortal)) {
                response.sendRedirect("/login/admin?error");
                return;
            }
            if ("CUSTOMER".equalsIgnoreCase(loginPortal)) {
                response.sendRedirect("/login/customer?error");
                return;
            }

            String referer = request.getHeader("Referer");
            if (referer != null && referer.contains("/login/admin")) {
                response.sendRedirect("/login/admin?error");
            } else if (referer != null && referer.contains("/login/customer")) {
                response.sendRedirect("/login/customer?error");
            } else {
                response.sendRedirect("/login?error");
            }
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Static resources & H2 console
                .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", "/webjars/**", "/h2-console/**").permitAll()

                // Public portal landing, authentication & error pages
                .requestMatchers("/", "/login", "/login/**", "/register", "/access-denied", "/error").permitAll()

                // Admin-only management endpoints: Brand catalog & mutations
                .requestMatchers("/brands", "/brands/new", "/brands/save", "/brands/edit/**", "/brands/update/**", "/brands/delete/**", "/brands/**").hasRole("ADMIN")

                // Admin-only management endpoints: Adding, Editing, Deleting Products
                .requestMatchers("/products/new", "/products/save", "/products/edit/**", "/products/update/**", "/products/delete/**").hasRole("ADMIN")

                // Products catalog view & Customer Storefront: accessible to both ADMIN and USER
                .requestMatchers("/products", "/shop").hasAnyRole("ADMIN", "USER")

                // Admin-only: User directory & management
                .requestMatchers("/users/**").hasRole("ADMIN")

                // Order placement: strictly ROLE_USER (Admins cannot place orders)
                .requestMatchers("/orders/new", "/orders/save").hasRole("USER")

                // Order editing & management: strictly ROLE_ADMIN (Users cannot edit/cancel/delete)
                .requestMatchers("/orders/edit/**", "/orders/update/**", "/orders/cancel/**", "/orders/delete/**").hasRole("ADMIN")

                // Order listing: accessible to both ADMIN and USER
                .requestMatchers("/orders").hasAnyRole("ADMIN", "USER")

                // Informational pages
                .requestMatchers("/about", "/contact").hasAnyRole("ADMIN", "USER")

                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(authenticationSuccessHandler())
                .failureHandler(authenticationFailureHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/access-denied")
            )
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**", "/register", "/brands/save", "/brands/update/**", "/products/save", "/products/update/**", "/orders/save", "/orders/update/**", "/users/save", "/users/update/**")
            )
            .headers(headers -> headers
                .frameOptions(frame -> frame.sameOrigin())
            );

        return http.build();
    }
}
