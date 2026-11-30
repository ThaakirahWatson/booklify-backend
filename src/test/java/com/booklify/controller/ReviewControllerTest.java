// Thaakirah Watson, 230037550
package com.booklify.controller;

import com.booklify.domain.Admin;
import com.booklify.domain.Book;
import com.booklify.domain.Review;
import com.booklify.domain.RegularUser;
import com.booklify.domain.enums.BookCondition;
import com.booklify.factory.BookFactory;
import com.booklify.factory.RegularUserFactory;
import com.booklify.factory.ReviewFactory;
import com.booklify.repository.AdminRepository;
import com.booklify.repository.BookRepository;
import com.booklify.repository.RegularUserRepository;
import com.booklify.repository.ReviewRepository;
import com.booklify.service.ReviewService;
import com.booklify.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private RegularUserRepository regularUserRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Review review;
    private RegularUser user;
    private Book book;
    private String bearer;
    // a second user who did not write the review, and an admin
    private RegularUser stranger;
    private String strangerBearer;
    private Admin admin;
    private String adminBearer;

    @BeforeEach
    void setUp() {
        // /reviews/** requires a login, and a review needs a persisted user and book.
        // Fresh user (unique email) and book per test, so no test relies on another's data.
        String email = "reviewer_" + UUID.randomUUID() + "@example.com";
        user = regularUserRepository.save(RegularUserFactory.createRegularUser(
                "Review Tester", email, "password123",
                LocalDateTime.now(), 4.0, "Test bio", LocalDateTime.now()));
        bearer = "Bearer " + jwtUtil.generateToken(email);

        book = bookRepository.save(BookFactory.createBook(
                "9780061122415", "Test Book", "Test Author", "Test Publisher",
                BookCondition.EXCELLENT, 199.99, "Unit test book",
                new byte[]{1, 2, 3}, user));

        review = ReviewFactory.createReview(5, "Amazing read!", LocalDate.now(), user, book);
        review = reviewService.save(review);

        String strangerEmail = "stranger_" + UUID.randomUUID() + "@example.com";
        stranger = regularUserRepository.save(RegularUserFactory.createRegularUser(
                "Stranger", strangerEmail, "password123",
                LocalDateTime.now(), 4.0, "Test bio", LocalDateTime.now()));
        strangerBearer = "Bearer " + jwtUtil.generateToken(strangerEmail);

        String adminEmail = "admin_" + UUID.randomUUID() + "@example.com";
        admin = adminRepository.save(new Admin.AdminBuilder()
                .setFullName("Admin").setEmail(adminEmail).setPassword("x").build());
        adminBearer = "Bearer " + jwtUtil.generateToken(adminEmail);
    }

    @AfterEach
    void tearDown() {
        // Remove everything this test created (reviews reference the book and user by FK),
        // so leftovers cannot break other tests, e.g. BookServiceTest.deleteAll
        reviewRepository.deleteAll(reviewRepository.findByUserId(user.getId()));
        reviewRepository.deleteAll(reviewRepository.findByUserId(stranger.getId()));
        bookRepository.delete(book);
        regularUserRepository.delete(user);
        regularUserRepository.delete(stranger);
        adminRepository.delete(admin);
    }

    @Test
    void create() throws Exception {
        Review newReview = ReviewFactory.createReview(4, "Good book", LocalDate.now(), user, book);

        // The controller answers 201 Created for a new review
        mockMvc.perform(
                        post("/reviews/create")
                                .header(HttpHeaders.AUTHORIZATION, bearer)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(newReview))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewId").isNumber())
                .andExpect(jsonPath("$.reviewRating").value(4))
                .andExpect(jsonPath("$.reviewComment").value("Good book"));
    }

    @Test
    void create_withoutToken_returns401() throws Exception {
        Review newReview = ReviewFactory.createReview(4, "Good book", LocalDate.now(), user, book);

        mockMvc.perform(
                        post("/reviews/create")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(newReview))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void read() throws Exception {
        mockMvc.perform(get("/reviews/read/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewRating").value(5))
                .andExpect(jsonPath("$.reviewComment").value("Amazing read!"));
    }

    @Test
    void update() throws Exception {
        Review updated = new Review.Builder()
                .copy(review)
                .setReviewRating(3)
                .setReviewComment("Average experience")
                .build();

        // The endpoint is PUT /reviews/update/{reviewId}
        mockMvc.perform(
                        put("/reviews/update/{id}", review.getReviewId())
                                .header(HttpHeaders.AUTHORIZATION, bearer)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updated))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewId").value(review.getReviewId().intValue()))
                .andExpect(jsonPath("$.reviewRating").value(3))
                .andExpect(jsonPath("$.reviewComment").value("Average experience"));
    }

    @Test
    void testDelete() throws Exception {
        mockMvc.perform(delete("/reviews/delete/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());

        assertThrows(RuntimeException.class, () -> reviewService.findById(review.getReviewId()));
    }

    @Test
    void getAll() throws Exception {
        mockMvc.perform(get("/reviews/getAll")
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reviewId", hasItem(review.getReviewId().intValue())));
    }

    // --- ownership ---

    private String changed(int rating) throws Exception {
        return objectMapper.writeValueAsString(new Review.Builder().copy(review)
                .setReviewRating(rating).setReviewComment("changed").build());
    }

    @Test
    void stranger_cannotUpdateOrDelete_403() throws Exception {
        mockMvc.perform(put("/reviews/update/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, strangerBearer)
                        .contentType(MediaType.APPLICATION_JSON).content(changed(1)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/reviews/delete/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, strangerBearer))
                .andExpect(status().isForbidden());

        Review stored = reviewService.findById(review.getReviewId());
        assertEquals(5, stored.getReviewRating());
        assertEquals("Amazing read!", stored.getReviewComment());
    }

    @Test
    void create_authorIsForcedToCaller() throws Exception {
        // stranger posts a review claiming the original user wrote it
        Review spoofed = ReviewFactory.createReview(1, "spoofed", LocalDate.now(), user, book);
        mockMvc.perform(post("/reviews/create")
                        .header(HttpHeaders.AUTHORIZATION, strangerBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(spoofed)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.id").value(stranger.getId().intValue()));
        assertTrue(reviewRepository.findByUserId(user.getId()).stream()
                .noneMatch(r -> "spoofed".equals(r.getReviewComment())));
    }

    @Test
    void update_keepsStoredAuthor() throws Exception {
        Review moved = new Review.Builder().copy(review).setUser(stranger).setReviewComment("mine now").build();
        mockMvc.perform(put("/reviews/update/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moved)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(user.getId().intValue()))
                .andExpect(jsonPath("$.reviewComment").value("mine now"));
    }

    @Test
    void admin_canUpdateAndDeleteAnyReview() throws Exception {
        mockMvc.perform(put("/reviews/update/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer)
                        .contentType(MediaType.APPLICATION_JSON).content(changed(2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewRating").value(2))
                .andExpect(jsonPath("$.user.id").value(user.getId().intValue()));
        mockMvc.perform(delete("/reviews/delete/{id}", review.getReviewId())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer))
                .andExpect(status().isNoContent());
    }

    @Test
    void admin_mayCreateForAnyUser() throws Exception {
        Review forUser = ReviewFactory.createReview(4, "by admin", LocalDate.now(), user, book);
        mockMvc.perform(post("/reviews/create")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forUser)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.id").value(user.getId().intValue()));
    }

    @Test
    void updateOrDeleteMissingReview_404() throws Exception {
        Review missing = new Review.Builder().copy(review).setReviewId(Long.MAX_VALUE).build();
        mockMvc.perform(put("/reviews/update/{id}", Long.MAX_VALUE)
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missing)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/reviews/delete/{id}", Long.MAX_VALUE)
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void readMissingReview_404() throws Exception {
        mockMvc.perform(get("/reviews/read/{id}", Long.MAX_VALUE)
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }
}
