package com.booklify.controller;

import com.booklify.domain.Admin;
import com.booklify.service.AdminService;
import com.booklify.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// End to end on the in-memory H2 test database: real unique keys, real password checks.
@SpringBootTest
@AutoConfigureMockMvc
class AuthStatusCodesTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    AdminService adminService;

    @Autowired
    JwtUtil jwtUtil;

    static String json(String email, String password) {
        return "{\"fullName\":\"T\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    @Test
    void duplicateUserSignup_409() throws Exception {
        String email = "dup_" + UUID.randomUUID() + "@test.com";
        mockMvc.perform(post("/api/regular-user/create").contentType(MediaType.APPLICATION_JSON).content(json(email, "pw123456")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/regular-user/create").contentType(MediaType.APPLICATION_JSON).content(json(email, "pw123456")))
                .andExpect(status().isConflict());
    }

    @Test
    void userLogin_wrongPasswordOrUnknownEmail_401() throws Exception {
        String email = "login_" + UUID.randomUUID() + "@test.com";
        mockMvc.perform(post("/api/regular-user/create").contentType(MediaType.APPLICATION_JSON).content(json(email, "right123")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/regular-user/login").contentType(MediaType.APPLICATION_JSON).content(json(email, "wrong123")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/regular-user/login").contentType(MediaType.APPLICATION_JSON).content(json("nobody@test.com", "x")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/regular-user/login").contentType(MediaType.APPLICATION_JSON).content(json(email, "right123")))
                .andExpect(status().isOk());
    }

    @Test
    void adminLoginWrongPassword_401_andDuplicateAdminCreate_409() throws Exception {
        String email = "admin_" + UUID.randomUUID() + "@test.com";
        adminService.save(new Admin.AdminBuilder().setFullName("Root").setEmail(email).setPassword("right123").build());
        String token = "Bearer " + jwtUtil.generateToken(email);

        mockMvc.perform(post("/api/admins/login").contentType(MediaType.APPLICATION_JSON).content(json(email, "wrong123")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admins/create").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(email, "another1")))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/admins/create").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(json("new_" + email, "another1")))
                .andExpect(status().isOk());
    }
}
