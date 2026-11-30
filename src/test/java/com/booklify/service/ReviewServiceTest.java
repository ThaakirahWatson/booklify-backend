// Thaakirah Watson, 230037550
package com.booklify.service;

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
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class ReviewServiceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private RegularUserRepository regularUserRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    private Review review;
    private RegularUser user;
    private Book book;

    @BeforeEach
    void setUp() {
        // A review needs a persisted user and book (both NOT NULL foreign keys).
        // Unique email per test so no test depends on rows left behind by another.
        user = regularUserRepository.save(RegularUserFactory.createRegularUser(
                "Review Tester", "review_" + UUID.randomUUID() + "@example.com", "password123",
                LocalDateTime.now(), 4.0, "Test bio", LocalDateTime.now()));

        book = bookRepository.save(BookFactory.createBook(
                "9780061122415", "JUnit Book", "Test Author", "Test Publisher",
                BookCondition.EXCELLENT, 150.0, "Book for testing purposes",
                new byte[]{1, 2, 3}, user));

        review = ReviewFactory.createReview(5, "Great book!", LocalDate.now(), user, book);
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
    void create() {
        Review created = reviewService.save(review);
        assertNotNull(created);
        assertNotNull(created.getReviewId());
        assertEquals(5, created.getReviewRating());
        assertEquals("Great book!", created.getReviewComment());
        assertNotNull(created.getUser());
        assertNotNull(created.getBook());
        assertEquals(user.getId(), created.getUser().getId());
        assertEquals(book.getBookID(), created.getBook().getBookID());
    }

    @Test
    void read() {
        Review created = reviewService.save(review);
        Review found = reviewService.findById(created.getReviewId());
        assertNotNull(found);
        assertEquals(created.getReviewId(), found.getReviewId());
    }

    @Test
    void update() {
        Review created = reviewService.save(review);

        Review updated = new Review.Builder()
                .copy(created)
                .setReviewRating(4)
                .setReviewComment("Good but not the best")
                .build();

        Review result = reviewService.update(updated);
        assertNotNull(result);
        assertEquals(created.getReviewId(), result.getReviewId());
        assertEquals(4, result.getReviewRating());
        assertEquals("Good but not the best", result.getReviewComment());
        assertEquals("Good but not the best", reviewService.findById(created.getReviewId()).getReviewComment());
    }

    @Test
    void delete() {
        Review created = reviewService.save(review);
        boolean deleted = reviewService.deleteById(created.getReviewId());
        assertTrue(deleted);
        assertThrows(RuntimeException.class, () -> reviewService.findById(created.getReviewId()));
    }

    @Test
    void getAll() {
        Review created = reviewService.save(review);
        List<Review> reviews = reviewService.getAll();
        assertNotNull(reviews);
        assertTrue(reviews.stream().anyMatch(r -> r.getReviewId().equals(created.getReviewId())));
    }
}
