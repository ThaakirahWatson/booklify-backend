package com.booklify.config;

import com.booklify.controller.AdminController;
import com.booklify.domain.Admin;
import com.booklify.domain.RegularUser;
import com.booklify.repository.RegularUserRepository;
import com.booklify.service.AdminService;
import com.booklify.service.RegularUserService;
import com.booklify.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Security rules only: services are mocked, no database needed.
@WebMvcTest(controllers = AdminController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class SecurityRulesTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JwtUtil jwtUtil;

    @MockitoBean
    AdminService adminService;

    @MockitoBean
    RegularUserService regularUserService;

    @MockitoBean
    RegularUserRepository regularUserRepository;

    String adminToken;
    String userAToken;

    @BeforeEach
    void setUp() {
        Admin admin = new Admin.AdminBuilder().setId(100L).setEmail("admin@test.com").setFullName("Admin").build();
        RegularUser userA = new RegularUser.RegularUserBuilder().setId(1L).setEmail("a@test.com").setFullName("A").build();

        when(adminService.findByEmail(anyString())).thenReturn(Optional.empty());
        when(regularUserService.findByEmail(anyString())).thenReturn(Optional.empty());
        when(adminService.findByEmail("admin@test.com")).thenReturn(Optional.of(admin));
        when(regularUserService.findByEmail("a@test.com")).thenReturn(Optional.of(userA));
        when(adminService.viewAllRegularUsers()).thenReturn(List.of());

        adminToken = "Bearer " + jwtUtil.generateToken("admin@test.com");
        userAToken = "Bearer " + jwtUtil.generateToken("a@test.com");
    }

    @Test
    void adminEndpoint_noToken_401() throws Exception {
        mockMvc.perform(get("/api/admins/users/all")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoint_badToken_401() throws Exception {
        mockMvc.perform(get("/api/admins/users/all").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoint_regularUser_403() throws Exception {
        mockMvc.perform(get("/api/admins/users/all").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpoint_admin_200() throws Exception {
        mockMvc.perform(get("/api/admins/users/all").header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void adminLogin_staysPublic() throws Exception {
        when(adminService.login("admin@test.com", "pw"))
                .thenReturn(new Admin.AdminBuilder().setEmail("admin@test.com").build());
        mockMvc.perform(post("/api/admins/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@test.com\",\"password\":\"pw\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminCreate_noToken_401() throws Exception {
        mockMvc.perform(post("/api/admins/create").contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN))
                .andExpect(status().isUnauthorized());
        verify(adminService, never()).save(any());
    }

    @Test
    void adminCreate_regularUser_403() throws Exception {
        mockMvc.perform(post("/api/admins/create").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN))
                .andExpect(status().isForbidden());
        verify(adminService, never()).save(any());
    }

    @Test
    void adminCreate_admin_200() throws Exception {
        when(adminService.save(any())).thenAnswer(inv -> inv.getArgument(0));
        mockMvc.perform(post("/api/admins/create").header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN))
                .andExpect(status().isOk());
    }

    static final String NEW_ADMIN = "{\"fullName\":\"New\",\"email\":\"new@test.com\",\"password\":\"pw123456\"}";
}
