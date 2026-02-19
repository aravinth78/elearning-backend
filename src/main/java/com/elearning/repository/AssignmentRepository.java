package com.elearning.repository;

import com.elearning.model.Assignment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentRepository extends MongoRepository<Assignment, String> {
    List<Assignment> findByCourseId(String courseId);
    List<Assignment> findByCourseIdAndModuleId(String courseId, String moduleId);
    List<Assignment> findByCreatedBy(String userId);
}
