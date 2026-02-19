package com.elearning.repository;

import com.elearning.model.Review;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends MongoRepository<Review, String> {
    List<Review> findByCourseId(String courseId);
    List<Review> findByCourseIdAndApproved(String courseId, boolean approved);
    List<Review> findByUserId(String userId);
    List<Review> findByApproved(boolean approved);
    boolean existsByCourseIdAndUserId(String courseId, String userId);
}
