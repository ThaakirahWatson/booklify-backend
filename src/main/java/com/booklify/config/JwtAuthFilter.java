package com.booklify.config;

import com.booklify.domain.Admin;
import com.booklify.domain.User;
import com.booklify.service.AdminService;
import com.booklify.service.RegularUserService;
import com.booklify.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtUtil jwtUtil;
    private final AdminService adminService;
    private final RegularUserService regularUserService;

    @Autowired
    public JwtAuthFilter(JwtUtil jwtUtil, @Lazy AdminService adminService, @Lazy RegularUserService regularUserService) {
        this.jwtUtil = jwtUtil;
        this.adminService = adminService;
        this.regularUserService = regularUserService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            String email = emailFrom(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null
                    && jwtUtil.isTokenValid(token, email)) {
                // Role comes from the account table the email belongs to, never from the client
                User user = adminService.findByEmail(email).<User>map(a -> a)
                        .or(() -> regularUserService.findByEmail(email))
                        .orElse(null);
                if (user != null) {
                    String role = user instanceof Admin ? "ROLE_ADMIN" : "ROLE_USER";
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            user, null, List.of(new SimpleGrantedAuthority(role)));
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    // Bad or expired token -> null, so the request stays anonymous and protected endpoints answer 401
    private String emailFrom(String token) {
        try {
            return jwtUtil.extractUsername(token);
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
