package com.booklify.config;

import com.booklify.controller.AdminController;
import com.booklify.controller.BookController;
import com.booklify.controller.RegularUserController;
import com.booklify.controller.OrderController;
import com.booklify.controller.PaymentController;
import com.booklify.domain.Admin;
import com.booklify.domain.Book;
import com.booklify.domain.Order;
import com.booklify.domain.RegularUser;
import com.booklify.repository.RegularUserRepository;
import com.booklify.service.AdminService;
import com.booklify.service.BookService;
import com.booklify.service.IPaymentService;
import com.booklify.service.OrderService;
import com.booklify.service.RegularUserService;
import com.booklify.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Security rules only: services are mocked, no database needed.
@WebMvcTest(controllers = {AdminController.class, OrderController.class, PaymentController.class,
        RegularUserController.class, BookController.class})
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

    @MockitoBean
    OrderService orderService;

    @MockitoBean
    IPaymentService paymentService;

    @MockitoBean
    BookService bookService;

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
        RegularUser userB = new RegularUser.RegularUserBuilder().setId(2L).setEmail("b@test.com").setFullName("B").build();
        when(orderService.findById(5L)).thenReturn(new Order.OrderBuilder().setOrderId(5L).setRegularUser(userB).build());
        when(orderService.findByRegularUserId(anyLong())).thenReturn(List.of());
        RegularUser userAWithHash = new RegularUser.RegularUserBuilder().setId(1L).setEmail("a@test.com")
                .setFullName("A").setPassword("$2a$10$secrethash").build();
        when(orderService.findById(6L)).thenReturn(new Order.OrderBuilder().setOrderId(6L).setRegularUser(userAWithHash).build());

        // book 8 belongs to user A, book 9 to user B
        when(bookService.findById(8L)).thenReturn(new Book.Builder().setBookID(8L).setTitle("A's").setUser(userA).build());
        when(bookService.findById(9L)).thenReturn(new Book.Builder().setBookID(9L).setTitle("B's").setUser(userB).build());
        when(bookService.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bookService.update(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bookService.deleteById(anyLong())).thenReturn(true);
        when(regularUserRepository.findById(2L)).thenReturn(Optional.of(userB));
        when(paymentService.save(any())).thenAnswer(inv -> inv.getArgument(0));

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

    // --- orders / payments (#20) ---

    @Test
    void orders_noToken_401() throws Exception {
        mockMvc.perform(get("/api/orders/getByUserId/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/orders/create").contentType(MediaType.APPLICATION_JSON)
                .content("{\"regularUser\":{\"id\":1}}")).andExpect(status().isUnauthorized());
    }

    @Test
    void orders_userReadsOwn_200() throws Exception {
        mockMvc.perform(get("/api/orders/getByUserId/1").header("Authorization", userAToken))
                .andExpect(status().isOk());
    }

    @Test
    void orders_userAReadsUserB_403() throws Exception {
        mockMvc.perform(get("/api/orders/getByUserId/2").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/orders/getById/5").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void orders_adminReadsAnyUser_200() throws Exception {
        mockMvc.perform(get("/api/orders/getByUserId/2").header("Authorization", adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders/getById/5").header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void orders_userACreatesForUserB_403() throws Exception {
        mockMvc.perform(post("/api/orders/create").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"regularUser\":{\"id\":2}}"))
                .andExpect(status().isForbidden());
        verify(orderService, never()).save(any());
    }

    @Test
    void orders_getAll_adminOnly() throws Exception {
        mockMvc.perform(get("/api/orders/getAll").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/orders/getAll").header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void payments_userAReadsUserB_403() throws Exception {
        mockMvc.perform(get("/api/payments/getByUser/2").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void payments_refundAndListing_adminOnly() throws Exception {
        mockMvc.perform(post("/api/payments/7/refund?amount=10").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/payments/getAll").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        verify(paymentService, never()).processRefund(anyLong(), org.mockito.ArgumentMatchers.anyDouble());
        mockMvc.perform(post("/api/payments/7/refund?amount=10").header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    // --- permitAll scope, password exposure, CORS ---

    @Test
    void regularUser_updateOrDeleteSomeoneElse_403() throws Exception {
        mockMvc.perform(put("/api/regular-user/update/2").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/regular-user/delete/2").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/regular-user/delete/2")).andExpect(status().isUnauthorized());
        verify(regularUserService, never()).deleteById(anyLong());
    }

    @Test
    void regularUser_deleteSelf_204() throws Exception {
        mockMvc.perform(delete("/api/regular-user/delete/1").header("Authorization", userAToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void regularUser_listAll_adminOnly() throws Exception {
        mockMvc.perform(get("/api/regular-user/getAll").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/regular-user/getAll").header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void regularUser_loginAndCreate_stayPublic() throws Exception {
        when(regularUserService.save(any())).thenAnswer(inv -> inv.getArgument(0));
        mockMvc.perform(post("/api/regular-user/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"N\",\"email\":\"n@test.com\",\"password\":\"pw123456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void books_readPublic_writeNeedsLogin() throws Exception {
        when(bookService.getAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/book/getAll")).andExpect(status().isOk());
        mockMvc.perform(delete("/api/book/delete/1")).andExpect(status().isUnauthorized());
        verify(bookService, never()).deleteById(anyLong());
    }

    @Test
    void orderJson_doesNotContainPasswordHash() throws Exception {
        mockMvc.perform(get("/api/orders/getById/6").header("Authorization", userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regularUser.email").value("a@test.com"))
                .andExpect(jsonPath("$.regularUser.password").doesNotExist());
    }

    @Test
    void corsPreflight_allowsAuthorizationHeader() throws Exception {
        mockMvc.perform(options("/api/orders/getByUserId/1")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    // --- book ownership ---

    static MockMultipartFile bookPart(String json) {
        return new MockMultipartFile("bookRequest", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes());
    }

    @Test
    void books_userACannotDeleteOrUpdateUserBsBook_403() throws Exception {
        mockMvc.perform(delete("/api/book/delete/9").header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/book/update").file(bookPart("{\"bookID\":9,\"title\":\"hijack\"}"))
                        .header("Authorization", userAToken))
                .andExpect(status().isForbidden());
        verify(bookService, never()).deleteById(anyLong());
        verify(bookService, never()).update(any());
    }

    @Test
    void books_ownerDeletes_204_missing_404() throws Exception {
        mockMvc.perform(delete("/api/book/delete/8").header("Authorization", userAToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/book/delete/77").header("Authorization", userAToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void books_adminDeletesAnyBook_204() throws Exception {
        mockMvc.perform(delete("/api/book/delete/9").header("Authorization", adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void books_ownerUpdate_cannotChangeOwner() throws Exception {
        mockMvc.perform(multipart("/api/book/update").file(bookPart("{\"bookID\":8,\"title\":\"new\",\"uploaderId\":2}"))
                        .header("Authorization", userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("new"))
                .andExpect(jsonPath("$.uploaderId").value(1));
    }

    @Test
    void books_createAsSomeoneElse_isForcedToCaller() throws Exception {
        mockMvc.perform(multipart("/api/book/create").file(bookPart("{\"title\":\"mine\",\"uploaderId\":2}"))
                        .header("Authorization", userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploaderId").value(1));
    }

    @Test
    void books_adminCreatesForUser_keepsUploaderId() throws Exception {
        mockMvc.perform(multipart("/api/book/create").file(bookPart("{\"title\":\"x\",\"uploaderId\":2}"))
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploaderId").value(2));
    }

    // --- payment must reference the caller's own order ---

    static String payment(long userId, long orderId) {
        return "{\"user\":{\"id\":" + userId + "},\"order\":{\"orderId\":" + orderId + "},\"paymentMethod\":\"Card\"}";
    }

    @Test
    void payments_createForSomeoneElsesOrder_403() throws Exception {
        mockMvc.perform(post("/api/payments/create").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content(payment(1, 5)))
                .andExpect(status().isForbidden());
        verify(paymentService, never()).save(any());
    }

    @Test
    void payments_createForMissingOrder_404() throws Exception {
        mockMvc.perform(post("/api/payments/create").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content(payment(1, 999)))
                .andExpect(status().isNotFound());
    }

    @Test
    void payments_createForOwnOrder_201() throws Exception {
        mockMvc.perform(post("/api/payments/create").header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON).content(payment(1, 6)))
                .andExpect(status().isCreated());
    }
}
