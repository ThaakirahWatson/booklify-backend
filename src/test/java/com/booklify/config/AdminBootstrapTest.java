package com.booklify.config;

import com.booklify.repository.AdminRepository;
import com.booklify.service.AdminService;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {

    AdminRepository repo = mock(AdminRepository.class);
    AdminService service = mock(AdminService.class);

    @Test
    void createsFirstAdminWhenNoneExists() {
        when(repo.count()).thenReturn(0L);
        new AdminBootstrap(repo, service, "root@test.com", "secret123").run();
        verify(service).save(argThat(a -> a.getEmail().equals("root@test.com") && a.getPassword().equals("secret123")));
    }

    @Test
    void skipsWhenAdminExists() {
        when(repo.count()).thenReturn(1L);
        new AdminBootstrap(repo, service, "root@test.com", "secret123").run();
        verify(service, never()).save(any());
    }

    @Test
    void skipsWhenNotConfigured() {
        when(repo.count()).thenReturn(0L);
        new AdminBootstrap(repo, service, "", "").run();
        verify(service, never()).save(any());
    }
}
