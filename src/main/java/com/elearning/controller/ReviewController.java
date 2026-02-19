package com.elearning.controller;

import com.elearning.model.Review;
import com.elearning.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ReviewController {
    
    private final ReviewService reviewService;
    
    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Review> createReview(@RequestBody Review review, Principal principal) {
        review.setUserId(principal.getName());
        Review savedReview = reviewService.createReview(review);
        return ResponseEntity.ok(savedReview);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Review> updateReview(@PathVariable String id, @RequestBody Review review) {
        Review updatedReview = reviewService.updateReview(id, review);
        return ResponseEntity.ok(updatedReview);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<Void> deleteReview(@PathVariable String id) {
        reviewService.deleteReview(id);
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Review>> getCourseReviews(@PathVariable String courseId) {
        List<Review> reviews = reviewService.getCourseReviews(courseId);
        return ResponseEntity.ok(reviews);
    }
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Review>> getUserReviews(@PathVariable String userId) {
        List<Review> reviews = reviewService.getUserReviews(userId);
        return ResponseEntity.ok(reviews);
    }
    
    @PostMapping("/{id}/helpful")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Review> markHelpful(@PathVariable String id, Principal principal) {
        Review review = reviewService.markHelpful(id, principal.getName());
        return ResponseEntity.ok(review);
    }
    
    @PostMapping("/{id}/unhelpful")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Review> markUnhelpful(@PathVariable String id, Principal principal) {
        Review review = reviewService.markUnhelpful(id, principal.getName());
        return ResponseEntity.ok(review);
    }
    
    @PostMapping("/{id}/moderate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Review> moderateReview(
        @PathVariable String id, 
        @RequestBody Map<String, Object> moderationData
    ) {
        boolean approved = (boolean) moderationData.get("approved");
        String adminNote = (String) moderationData.getOrDefault("adminNote", "");
        
        Review review = reviewService.moderateReview(id, approved, adminNote);
        return ResponseEntity.ok(review);
    }
    
    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Review>> getPendingReviews() {
        List<Review> reviews = reviewService.getPendingReviews();
        return ResponseEntity.ok(reviews);
    }
}
