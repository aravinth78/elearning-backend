package com.elearning.controller;

import com.elearning.dto.SubmitExamRequest;
import com.elearning.model.ExamSubmission;
import com.elearning.model.User;
import com.elearning.service.ExamSubmissionService;
import com.elearning.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exam-submissions")
@CrossOrigin(origins = "*")
public class ExamSubmissionController {
    
    @Autowired
    private ExamSubmissionService submissionService;
    
    @Autowired
    private UserService userService;
    
    @PostMapping("/start/{examId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamSubmission> startExam(
            @PathVariable String examId,
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        String couponCode = request != null ? request.get("couponCode") : null;
        
        System.out.println("=== START EXAM REQUEST ===");
        System.out.println("Email from auth: " + email);
        System.out.println("User ID: " + user.getId());
        System.out.println("Exam ID: " + examId);
        System.out.println("Coupon Code: " + couponCode);
        
        return ResponseEntity.ok(submissionService.startExam(examId, user.getId(), couponCode));
    }
    
    @PostMapping("/{submissionId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamSubmission> submitExam(
            @PathVariable String submissionId,
            @RequestBody SubmitExamRequest request) {
        return ResponseEntity.ok(submissionService.submitExam(submissionId, request.getAnswers()));
    }
    
    @PostMapping("/{submissionId}/grade-text")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ExamSubmission> gradeTextAnswer(
            @PathVariable String submissionId,
            @RequestBody Map<String, Object> request) {
        String questionId = (String) request.get("questionId");
        int marks = (Integer) request.get("marks");
        String comment = (String) request.get("comment");
        
        return ResponseEntity.ok(submissionService.gradeTextAnswer(
            submissionId, questionId, marks, comment));
    }
    
    @PostMapping("/{submissionId}/grade-answer")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ExamSubmission> gradeAnswer(
            @PathVariable String submissionId,
            @RequestBody Map<String, Object> request) {
        String questionId = (String) request.get("questionId");
        int marks = (Integer) request.get("marks");
        String comment = (String) request.get("comment");
        
        return ResponseEntity.ok(submissionService.gradeAnswer(
            submissionId, questionId, marks, comment));
    }
    
    @PostMapping("/{submissionId}/mark-graded")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ExamSubmission> markAsGraded(@PathVariable String submissionId) {
        return ResponseEntity.ok(submissionService.markAsGraded(submissionId));
    }
    
    @PostMapping("/{submissionId}/publish-results")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ExamSubmission> publishResults(
            @PathVariable String submissionId,
            @RequestBody Map<String, String> request) {
        String feedback = request.get("feedback");
        return ResponseEntity.ok(submissionService.publishResults(submissionId, feedback));
    }
    
    @GetMapping("/exam/{examId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<ExamSubmission>> getSubmissionsByExam(@PathVariable String examId) {
        return ResponseEntity.ok(submissionService.getSubmissionsByExam(examId));
    }
    
    @GetMapping("/exam/{examId}/pending")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<ExamSubmission>> getPendingGrading(@PathVariable String examId) {
        return ResponseEntity.ok(submissionService.getPendingGrading(examId));
    }
    
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<ExamSubmission>> getSubmissionsByStudent(@PathVariable String studentId) {
        return ResponseEntity.ok(submissionService.getSubmissionsByStudent(studentId));
    }
    
    @GetMapping("/{submissionId}")
    public ResponseEntity<ExamSubmission> getSubmission(@PathVariable String submissionId) {
        return ResponseEntity.ok(submissionService.getSubmission(submissionId));
    }
    
    @PostMapping("/{submissionId}/revoke")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> revokeSubmission(@PathVariable String submissionId) {
        submissionService.revokeSubmission(submissionId);
        return ResponseEntity.ok(Map.of("message", "Submission revoked successfully. Student can now retake the exam."));
    }
    
    @GetMapping("/my-submission/{examId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ExamSubmission> getMySubmission(
            @PathVariable String examId,
            Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        ExamSubmission submission = submissionService.getStudentSubmission(examId, user.getId());
        if (submission == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(submission);
    }
    
    @PostMapping("/run-code")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> runCode(@RequestBody Map<String, Object> request) {
        String code = (String) request.get("code");
        String language = (String) request.get("language");
        String examId = (String) request.get("examId");
        String questionId = (String) request.get("questionId");
        
        return ResponseEntity.ok(submissionService.runCodeAgainstTestCases(code, language, examId, questionId));
    }
}
