package com.elearning.controller;

import com.elearning.model.Exam;
import com.elearning.service.ExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
@CrossOrigin(origins = "*")
public class ExamController {
    
    @Autowired
    private ExamService examService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Exam> createExam(@RequestBody Exam exam) {
        return ResponseEntity.ok(examService.createExam(exam));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Exam> getExamById(@PathVariable String id) {
        return ResponseEntity.ok(examService.getExamById(id));
    }
    
    /**
     * Get exam for student - hidden test case details are filtered from coding questions
     */
    @GetMapping("/{id}/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Exam> getExamForStudent(@PathVariable String id) {
        return ResponseEntity.ok(examService.getExamForStudent(id));
    }
    
    @GetMapping
    public ResponseEntity<List<Exam>> getAllExams() {
        return ResponseEntity.ok(examService.getAllExams());
    }
    
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Exam>> getExamsByCourse(@PathVariable String courseId) {
        return ResponseEntity.ok(examService.getExamsByCourse(courseId));
    }
    
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Exam>> getExamsForStudent(@PathVariable String studentId, Authentication authentication) {
        return ResponseEntity.ok(examService.getExamsForStudent(studentId));
    }
    
    @GetMapping("/creator/{creatorId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Exam>> getExamsByCreator(@PathVariable String creatorId) {
        return ResponseEntity.ok(examService.getExamsByCreator(creatorId));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Exam> updateExam(@PathVariable String id, @RequestBody Exam exam) {
        return ResponseEntity.ok(examService.updateExam(id, exam));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteExam(@PathVariable String id) {
        examService.deleteExam(id);
        return ResponseEntity.ok(Map.of("message", "Exam deleted successfully"));
    }
    
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Exam> publishExam(@PathVariable String id) {
        return ResponseEntity.ok(examService.publishExam(id));
    }
    
    @PostMapping("/{id}/schedule")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Exam> scheduleExam(
            @PathVariable String id,
            @RequestBody Map<String, Object> request,
            Authentication authentication) {
        
        String scheduledAtStr = (String) request.get("scheduledDate");
        if (scheduledAtStr == null) {
            scheduledAtStr = (String) request.get("scheduledAt");
        }
        
        LocalDateTime scheduledAt = LocalDateTime.parse(scheduledAtStr);
        
        String userId = authentication.getName();
        
        Exam scheduledExam = examService.scheduleExam(id, scheduledAt, userId);
        
        return ResponseEntity.ok(scheduledExam);
    }
}
