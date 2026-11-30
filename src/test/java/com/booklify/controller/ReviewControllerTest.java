// Thaakirah Watson, 230037550
package com.booklify.controller;

import com.booklify.domain.Book;
import com.booklify.domain.Review;
import com.booklify.domain.RegularUser;
import com.booklify.domain.enums.BookCondition;
import com.booklify.factory.BookFactory;
import com.booklify.factory.RegularUserFactory;
import com.booklify.factory.ReviewFactory;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    private ObjectMapper objectMapper;

    private Review review;
    private RegularUser user;
    private Book book;
    private String bearer;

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
    }

    @AfterEach
    void tearDown() {
        // Remove everything this test created (reviews reference the book and user by FK),
        // so leftovers cannot break other tests, e.g. BookServiceTest.deleteAll
        reviewRepository.deleteAll(reviewRepository.findByUserId(user.getId()));
        bookRepository.delete(book);
        regularUserRepository.delete(user);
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
}
