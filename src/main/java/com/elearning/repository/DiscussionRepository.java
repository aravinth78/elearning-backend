package com.elearning.repository;

import com.elearning.model.Discussion;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiscussionRepository extends MongoRepository<Discussion, String> {
    List<Discussion> findByCourseId(String courseId);
    List<Discussion> findByCourseIdAndModuleId(String courseId, String moduleId);
    List<Discussion> findByUserId(String userId);
    long countByUserId(String userId);
}
