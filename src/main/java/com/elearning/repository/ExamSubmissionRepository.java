package com.elearning.repository;

import com.elearning.model.ExamSubmission;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamSubmissionRepository extends MongoRepository<ExamSubmission, String> {
    List<ExamSubmission> findByExamId(String examId);
    List<ExamSubmission> findByStudentId(String studentId);
    Optional<ExamSubmission> findByExamIdAndStudentId(String examId, String studentId);
    List<ExamSubmission> findByExamIdAndIsGraded(String examId, boolean isGraded);
}
