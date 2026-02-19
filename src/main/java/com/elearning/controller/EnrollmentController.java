package com.elearning.controller;

import com.elearning.model.Enrollment;
import com.elearning.service.EnrollmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enrollments")
@CrossOrigin(origins = "*")
public class EnrollmentController {
    
    @Autowired
    private EnrollmentService enrollmentService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Enrollment> enrollStudent(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String courseId = request.get("courseId");
        return ResponseEntity.ok(enrollmentService.enrollStudent(userId, courseId));
    }
    
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Enrollment>> getUserEnrollments(@PathVariable String userId) {
        return ResponseEntity.ok(enrollmentService.getUserEnrollments(userId));
    }
    
    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Enrollment>> getCourseEnrollments(@PathVariable String courseId) {
        return ResponseEntity.ok(enrollmentService.getCourseEnrollments(courseId));
    }
    
    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Enrollment> getEnrollment(@RequestParam String userId, @RequestParam String courseId) {
        return ResponseEntity.ok(enrollmentService.getEnrollment(userId, courseId));
    }
    
    @PostMapping("/progress")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Enrollment> updateProgress(@RequestBody Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String courseId = (String) request.get("courseId");
        String moduleId = (String) request.get("moduleId");
        boolean completed = (boolean) request.get("completed");
        Number videoProgressValue = (Number) request.getOrDefault("videoProgress", 0);
        int videoProgress = videoProgressValue != null ? videoProgressValue.intValue() : 0;
        Number quizScoreValue = request.containsKey("quizScore") ? (Number) request.get("quizScore") : null;
        Integer quizScore = quizScoreValue != null ? quizScoreValue.intValue() : null;
        Boolean quizPassed = request.containsKey("quizPassed") ? (Boolean) request.get("quizPassed") : null;
        
        return ResponseEntity.ok(
                enrollmentService.updateProgress(userId, courseId, moduleId, completed, videoProgress, quizScore, quizPassed)
        );
    }
    
    @PostMapping("/skill-test")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Enrollment> submitSkillTest(@RequestBody Map<String, Object> request) {
        String userId = (String) request.get("userId");
        String courseId = (String) request.get("courseId");
        int score = (int) request.get("score");
        @SuppressWarnings("unchecked")
        List<String> modulesToSkip = (List<String>) request.get("modulesToSkip");
        
        return ResponseEntity.ok(enrollmentService.submitSkillTest(userId, courseId, score, modulesToSkip));
    }
    
    @DeleteMapping("/unenroll")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> unenrollStudent(
            @RequestParam String userId, 
            @RequestParam String courseId) {
        enrollmentService.unenrollStudent(userId, courseId);
        return ResponseEntity.ok(Map.of("message", "Student unenrolled successfully"));
    }
    
    @GetMapping("/course/{courseId}/detailed")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getCourseEnrollmentsWithDetails(@PathVariable String courseId) {
        return ResponseEntity.ok(enrollmentService.getCourseEnrollmentsWithDetails(courseId));
    }
}
