package com.elearning.service;

import com.elearning.model.Review;
import com.elearning.model.Course;
import com.elearning.model.Badge;
import com.elearning.repository.ReviewRepository;
import com.elearning.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    
    private final ReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final BadgeService badgeService;
    
    public Review createReview(Review review) {
        // Check if user already reviewed this course
        if (reviewRepository.existsByCourseIdAndUserId(review.getCourseId(), review.getUserId())) {
            throw new RuntimeException("You have already reviewed this course");
        }
        
        review.setCreatedAt(LocalDateTime.now());
        review.setApproved(true); // Auto-approve by default, can be changed for moderation
        Review savedReview = reviewRepository.save(review);
        
        // Update course average rating
        updateCourseRating(review.getCourseId());
        
        return savedReview;
    }
    
    public Review updateReview(String reviewId, Review updatedReview) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RuntimeException("Review not found"));
        
        review.setRating(updatedReview.getRating());
        review.setComment(updatedReview.getComment());
        review.setUpdatedAt(LocalDateTime.now());
        
        Review savedReview = reviewRepository.save(review);
        updateCourseRating(review.getCourseId());
        
        return savedReview;
    }
    
    public void deleteReview(String reviewId) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RuntimeException("Review not found"));
        
        String courseId = review.getCourseId();
        reviewRepository.deleteById(reviewId);
        updateCourseRating(courseId);
    }
    
    public List<Review> getCourseReviews(String courseId) {
        return reviewRepository.findByCourseIdAndApproved(courseId, true);
    }
    
    public List<Review> getUserReviews(String userId) {
        return reviewRepository.findByUserId(userId);
    }
    
    public Review markHelpful(String reviewId, String userId) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RuntimeException("Review not found"));
        
        // Toggle behavior - if already marked helpful, remove the vote
        if (review.getHelpfulVotes().contains(userId)) {
            review.getHelpfulVotes().remove(userId);
        } else {
            review.getHelpfulVotes().add(userId);
            review.getUnhelpfulVotes().remove(userId); // Remove unhelpful if present
        }
        
        Review savedReview = reviewRepository.save(review);
        
        // Check if reviewer should get HELPFUL_REVIEWER badge (50+ helpful votes across all reviews)
        List<Review> reviewerReviews = reviewRepository.findByUserId(review.getUserId());
        int totalHelpfulVotes = reviewerReviews.stream()
            .mapToInt(r -> r.getHelpfulVotes().size())
            .sum();
        
        if (totalHelpfulVotes >= 50) {
            badgeService.awardBadge(review.getUserId(), Badge.BadgeType.HELPFUL_REVIEWER, null);
        }
        
        return savedReview;
    }
    
    public Review markUnhelpful(String reviewId, String userId) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RuntimeException("Review not found"));
        
        // Toggle behavior - if already marked unhelpful, remove the vote
        if (review.getUnhelpfulVotes().contains(userId)) {
            review.getUnhelpfulVotes().remove(userId);
        } else {
            review.getUnhelpfulVotes().add(userId);
            review.getHelpfulVotes().remove(userId); // Remove helpful if present
        }
        
        return reviewRepository.save(review);
    }
    
    public Review moderateReview(String reviewId, boolean approved, String adminNote) {
        Review review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new RuntimeException("Review not found"));
        
        review.setApproved(approved);
        review.setAdminNote(adminNote);
        
        Review savedReview = reviewRepository.save(review);
        updateCourseRating(review.getCourseId());
        
        return savedReview;
    }
    
    public List<Review> getPendingReviews() {
        return reviewRepository.findByApproved(false);
    }
    
    @Transactional
    private void updateCourseRating(String courseId) {
        List<Review> approvedReviews = reviewRepository.findByCourseIdAndApproved(courseId, true);
        
        if (approvedReviews.isEmpty()) {
            Course course = courseRepository.findById(courseId).orElse(null);
            if (course != null) {
                course.setAverageRating(0.0);
                course.setTotalReviews(0);
                courseRepository.save(course);
            }
            return;
        }
        
        double averageRating = approvedReviews.stream()
            .mapToInt(Review::getRating)
            .average()
            .orElse(0.0);
        
        Course course = courseRepository.findById(courseId).orElse(null);
        if (course != null) {
            course.setAverageRating(Math.round(averageRating * 10.0) / 10.0); // Round to 1 decimal
            course.setTotalReviews(approvedReviews.size());
            courseRepository.save(course);
        }
    }
}
