package com.booklify.config;

import com.booklify.domain.Admin;
import com.booklify.repository.AdminRepository;
import com.booklify.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Creates the first admin on startup, because /api/admins/create now needs an existing admin.
// Runs only when no admin exists and both BOOKLIFY_ADMIN_EMAIL and BOOKLIFY_ADMIN_PASSWORD are set.
@Component
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AdminRepository adminRepository;
    private final AdminService adminService;
    private final String email;
    private final String password;

    public AdminBootstrap(AdminRepository adminRepository, AdminService adminService,
                          @Value("${booklify.bootstrap-admin.email:}") String email,
                          @Value("${booklify.bootstrap-admin.password:}") String password) {
        this.adminRepository = adminRepository;
        this.adminService = adminService;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.isBlank() || adminRepository.count() > 0) {
            return;
        }
        adminService.save(new Admin.AdminBuilder()
                .setFullName("Administrator")
                .setEmail(email)
                .setPassword(password)
                .build());
        logger.info("Created bootstrap admin {}", email);
    }
}
