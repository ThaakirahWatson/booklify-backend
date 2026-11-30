// Thaakirah Watson, 230037550
package com.booklify.controller;

import com.booklify.domain.RegularUser;
import com.booklify.domain.Review;
import com.booklify.service.ReviewService;
import com.booklify.util.AuthUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/create")
    public ResponseEntity<Review> create(@RequestBody Review review) {
        if (review == null) {
            return ResponseEntity.badRequest().build();
        }
        // Users always review as themselves; only an admin may set the author from the body
        if (!AuthUtil.isAdmin()) {
            if (!(AuthUtil.currentUser() instanceof RegularUser caller)) {
                return ResponseEntity.status(403).build();
            }
            review = new Review.Builder().copy(review).setUser(caller).build();
        }
        if (review.getUser() == null) {
            return ResponseEntity.badRequest().build();
        }
        Review createdReview = reviewService.save(review);
        return ResponseEntity.status(201).body(createdReview);
    }

    @GetMapping("/read/{id}")
    public ResponseEntity<Review> read(@PathVariable Long id) {
        Review review = reviewService.findById(id);
        if (review != null) {
            return ResponseEntity.ok(review);
        }
        return ResponseEntity.notFound().build();
    }

    @PutMapping("/update/{reviewId}")
    public ResponseEntity<Review> update(@RequestBody Review review) {
        if (review == null || review.getReviewId() == null) {
            return ResponseEntity.badRequest().build();
        }
        Review existing = findReview(review.getReviewId());
        if (existing == null) {
            return ResponseEntity.notFound().build();
        }
        if (!AuthUtil.canAccess(existing.getUser())) {
            return ResponseEntity.status(403).build();
        }
        // The author never changes on update; a user in the body is ignored
        review = new Review.Builder().copy(review).setUser((RegularUser) existing.getUser()).build();

        Review updatedReview = reviewService.update(review);
        if (updatedReview != null) {
            return ResponseEntity.ok(updatedReview);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Review existing = findReview(id);
        if (existing == null) {
            return ResponseEntity.notFound().build();
        }
        if (!AuthUtil.canAccess(existing.getUser())) {
            return ResponseEntity.status(403).build();
        }
        boolean deleted = reviewService.deleteById(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/getAll")
    public ResponseEntity<List<Review>> getAll() {
        List<Review> reviews = reviewService.getAll();
        if (reviews.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/book/{bookId}")
    public ResponseEntity<List<Review>> getReviewsByBook(@PathVariable Long bookId) {
        List<Review> reviews = reviewService.getReviewsByBook(bookId);
        if (reviews.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Review>> getReviewsByUser(@PathVariable Long userId) {
        List<Review> reviews = reviewService.getReviewsByRegularUser(userId);
        if (reviews.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(reviews);
    }

    // null when the review does not exist (the service throws instead)
    private Review findReview(Long id) {
        try {
            return reviewService.findById(id);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
