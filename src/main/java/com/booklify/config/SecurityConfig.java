package com.booklify.config;

import com.booklify.config.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults()) // No .and() needed
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/regular-user/login").permitAll()
                        .requestMatchers("/api/regular-user/create").permitAll()
                        // Other regular-user endpoints need a login; update/delete are self-or-admin (controller)
                        .requestMatchers("/api/regular-user/getAll", "/api/regular-user/getByFullName/**").hasRole("ADMIN")
                        .requestMatchers("/api/admins/login").permitAll()
                        .requestMatchers("/api/admins/**").hasRole("ADMIN")
                        // Bulk listings, status changes and refunds are admin-only; the rest of
                        // orders/orderItems/payments needs a login and is ownership-checked in the controllers
                        .requestMatchers("/api/orders/getAll", "/api/orders/getByOrderDate/**",
                                "/api/orderItems/getAll", "/api/orderItems/getByOrderStatus/**",
                                "/api/orderItems/getByBookId/**", "/api/orderItems/update/**",
                                "/api/payments/getAll", "/api/payments/getByStatus/**",
                                "/api/payments/update/**", "/api/payments/delete/**",
                                "/api/payments/*/refund").hasRole("ADMIN")
                        // Browsing books is public; create/update/delete need a login
                        .requestMatchers(HttpMethod.GET, "/api/book/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // No/invalid token -> 401 (default would be 403); valid token but wrong role -> 403
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}