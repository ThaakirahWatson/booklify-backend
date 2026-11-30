package com.booklify.controller;

import com.booklify.domain.Admin;
import com.booklify.domain.Book;
import com.booklify.domain.Order;
import com.booklify.domain.OrderItem;
import com.booklify.domain.RegularUser;
import com.booklify.domain.Review;
import com.booklify.domain.enums.BookCondition;
import com.booklify.domain.enums.OrderStatus;
import com.booklify.factory.BookFactory;
import com.booklify.factory.RegularUserFactory;
import com.booklify.factory.ReviewFactory;
import com.booklify.repository.AdminRepository;
import com.booklify.repository.BookRepository;
import com.booklify.repository.OrderItemRepository;
import com.booklify.repository.OrderRepository;
import com.booklify.repository.RegularUserRepository;
import com.booklify.repository.ReviewRepository;
import com.booklify.util.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Deleting a book on the H2 test database: reviews go with it, ordered books are kept (409).
@SpringBootTest
@AutoConfigureMockMvc
class BookDeleteTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @Autowired RegularUserRepository regularUserRepository;
    @Autowired AdminRepository adminRepository;
    @Autowired BookRepository bookRepository;
    @Autowired ReviewRepository reviewRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired OrderItemRepository orderItemRepository;

    RegularUser owner;
    String ownerBearer;
    Admin admin;
    String adminBearer;
    Book book;
    Order order;

    @BeforeEach
    void setUp() {
        String email = "seller_" + UUID.randomUUID() + "@example.com";
        owner = regularUserRepository.save(RegularUserFactory.createRegularUser(
                "Seller", email, "password123", LocalDateTime.now(), 4.0, "bio", LocalDateTime.now()));
        ownerBearer = "Bearer " + jwtUtil.generateToken(email);

        String adminEmail = "admin_" + UUID.randomUUID() + "@example.com";
        admin = adminRepository.save(new Admin.AdminBuilder().setFullName("Admin").setEmail(adminEmail).setPassword("x").build());
        adminBearer = "Bearer " + jwtUtil.generateToken(adminEmail);

        book = bookRepository.save(BookFactory.createBook("9780061122415", "Delete Me", "Author", "Publisher",
                BookCondition.EXCELLENT, 50.0, "desc", new byte[]{1}, owner));
    }

    @AfterEach
    void tearDown() {
        if (order != null) {
            orderItemRepository.deleteAll(orderItemRepository.findByOrder_OrderId(order.getOrderId()));
            orderRepository.delete(order);
        }
        reviewRepository.deleteAll(reviewRepository.findByBook_BookID(book.getBookID()));
        bookRepository.findById(book.getBookID()).ifPresent(bookRepository::delete);
        regularUserRepository.delete(owner);
        adminRepository.delete(admin);
    }

    private Review addReview() {
        return reviewRepository.save(ReviewFactory.createReview(5, "great", LocalDate.now(), owner, book));
    }

    private void addToOrder() {
        order = orderRepository.save(new Order.OrderBuilder().setRegularUser(owner).setOrderDate(LocalDateTime.now()).build());
        orderItemRepository.save(new OrderItem.OrderItemBuilder()
                .setQuantity(1).setTotalAmount(50.0).setOrderStatus(OrderStatus.PENDING)
                .setBook(book).setOrder(order).build());
    }

    @Test
    void ownerDeletesBookWithReviews_204_andReviewsGone() throws Exception {
        Review review = addReview();

        mockMvc.perform(delete("/api/book/delete/{id}", book.getBookID()).header(HttpHeaders.AUTHORIZATION, ownerBearer))
                .andExpect(status().isNoContent());

        assertFalse(bookRepository.existsById(book.getBookID()));
        assertFalse(reviewRepository.existsById(review.getReviewId()));
    }

    @Test
    void adminDeletesBookWithReviews_204() throws Exception {
        Review review = addReview();

        mockMvc.perform(delete("/api/admins/deleteBook/{id}", book.getBookID()).header(HttpHeaders.AUTHORIZATION, adminBearer))
                .andExpect(status().isNoContent());

        assertFalse(bookRepository.existsById(book.getBookID()));
        assertFalse(reviewRepository.existsById(review.getReviewId()));
    }

    @Test
    void bookInAnOrder_409_andNothingDeleted() throws Exception {
        Review review = addReview();
        addToOrder();

        mockMvc.perform(delete("/api/book/delete/{id}", book.getBookID()).header(HttpHeaders.AUTHORIZATION, ownerBearer))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This book is part of existing orders and cannot be deleted"));
        mockMvc.perform(delete("/api/admins/deleteBook/{id}", book.getBookID()).header(HttpHeaders.AUTHORIZATION, adminBearer))
                .andExpect(status().isConflict());

        // the check runs before anything is removed, so the reviews are still there too
        assertTrue(bookRepository.existsById(book.getBookID()));
        assertTrue(reviewRepository.existsById(review.getReviewId()));
    }

    @Test
    void missingBook_404() throws Exception {
        mockMvc.perform(delete("/api/book/delete/{id}", Long.MAX_VALUE).header(HttpHeaders.AUTHORIZATION, ownerBearer))
                .andExpect(status().isNotFound());
    }
}
