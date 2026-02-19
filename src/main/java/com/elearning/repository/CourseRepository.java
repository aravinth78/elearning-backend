package com.elearning.repository;

import com.elearning.model.Course;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseRepository extends MongoRepository<Course, String> {
    List<Course> findByCreatorId(String creatorId);
    List<Course> findByIsPublished(boolean isPublished);
    List<Course> findByCategory(String category);
    List<Course> findByTitleContainingIgnoreCase(String title);
    List<Course> findByTitleContainingIgnoreCaseAndIsPublished(String title, boolean isPublished);
}
