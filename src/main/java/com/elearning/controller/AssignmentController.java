package com.elearning.controller;

import com.elearning.model.Assignment;
import com.elearning.model.Submission;
import com.elearning.service.AssignmentService;
import com.elearning.service.Judge0Service;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AssignmentController {
    
    private final AssignmentService assignmentService;
    private final Judge0Service judge0Service;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Assignment> createAssignment(@RequestBody Assignment assignment, Principal principal) {
        assignment.setCreatedBy(principal.getName());
        Assignment savedAssignment = assignmentService.createAssignment(assignment);
        return ResponseEntity.ok(savedAssignment);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Assignment> updateAssignment(@PathVariable String id, @RequestBody Assignment assignment) {
        Assignment updatedAssignment = assignmentService.updateAssignment(id, assignment);
        return ResponseEntity.ok(updatedAssignment);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Void> deleteAssignment(@PathVariable String id) {
        assignmentService.deleteAssignment(id);
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Assignment> getAssignment(@PathVariable String id) {
        Assignment assignment = assignmentService.getAssignment(id);
        return ResponseEntity.ok(assignment);
    }
    
    /**
     * Get assignment for student - hidden test case details are filtered
     */
    @GetMapping("/{id}/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Assignment> getAssignmentForStudent(@PathVariable String id) {
        Assignment assignment = assignmentService.getAssignmentForStudent(id);
        return ResponseEntity.ok(assignment);
    }
    
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Assignment>> getCourseAssignments(@PathVariable String courseId) {
        List<Assignment> assignments = assignmentService.getCourseAssignments(courseId);
        return ResponseEntity.ok(assignments);
    }
    
    @GetMapping("/course/{courseId}/module/{moduleId}")
    public ResponseEntity<List<Assignment>> getModuleAssignments(
        @PathVariable String courseId,
        @PathVariable String moduleId
    ) {
        List<Assignment> assignments = assignmentService.getModuleAssignments(courseId, moduleId);
        return ResponseEntity.ok(assignments);
    }
    
    @GetMapping("/teacher")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Assignment>> getTeacherAssignments(Principal principal) {
        List<Assignment> assignments = assignmentService.getTeacherAssignments(principal.getName());
        return ResponseEntity.ok(assignments);
    }
    
    // Submission endpoints
    @PostMapping("/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Submission> submitAssignment(@RequestBody Submission submission, Principal principal) {
        submission.setStudentId(principal.getName());
        Submission savedSubmission = assignmentService.submitAssignment(submission);
        return ResponseEntity.ok(savedSubmission);
    }
    
    @PostMapping("/submissions/{id}/grade")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Submission> gradeSubmission(
        @PathVariable String id,
        @RequestBody Map<String, Object> gradeData,
        Principal principal
    ) {
        double score = ((Number) gradeData.get("score")).doubleValue();
        String feedback = (String) gradeData.get("feedback");
        
        Submission gradedSubmission = assignmentService.gradeSubmission(id, score, feedback, principal.getName());
        return ResponseEntity.ok(gradedSubmission);
    }
    
    @PostMapping("/submissions/{id}/peer-review")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Submission> addPeerReview(
        @PathVariable String id,
        @RequestBody Map<String, Object> reviewData,
        Principal principal
    ) {
        double score = ((Number) reviewData.get("score")).doubleValue();
        String feedback = (String) reviewData.get("feedback");
        
        Submission submission = assignmentService.addPeerReview(id, principal.getName(), score, feedback);
        return ResponseEntity.ok(submission);
    }
    
    @GetMapping("/{assignmentId}/submissions")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Submission>> getAssignmentSubmissions(@PathVariable String assignmentId) {
        List<Submission> submissions = assignmentService.getAssignmentSubmissions(assignmentId);
        return ResponseEntity.ok(submissions);
    }
    
    @GetMapping("/my-submissions")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Submission>> getMySubmissions(Principal principal) {
        List<Submission> submissions = assignmentService.getStudentSubmissions(principal.getName());
        return ResponseEntity.ok(submissions);
    }
    
    @GetMapping("/{assignmentId}/my-submission")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Submission> getMySubmission(@PathVariable String assignmentId, Principal principal) {
        Submission submission = assignmentService.getStudentSubmission(assignmentId, principal.getName());
        return ResponseEntity.ok(submission);
    }
    
    @DeleteMapping("/submissions/{id}/revoke")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Void> revokeSubmission(@PathVariable String id, Principal principal) {
        assignmentService.revokeSubmission(id, principal.getName());
        return ResponseEntity.ok().build();
    }
    
    // Code execution endpoint
    @PostMapping("/run-code")
    public ResponseEntity<Map<String, Object>> runCode(@RequestBody Map<String, Object> codeData) {
        try {
            // Validate input
            if (codeData == null) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "error", "No data provided"
                ));
            }
            
            String code = (String) codeData.get("code");
            String language = (String) codeData.get("language");
            
            if (code == null || code.trim().isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "error", "Code is required"
                ));
            }
            
            if (language == null || language.trim().isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "error", "Language is required"
                ));
            }
            
            int timeLimit = codeData.get("timeLimit") != null ? 
                ((Number) codeData.get("timeLimit")).intValue() : 10;
            
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> testCasesRaw = (List<Map<String, Object>>) codeData.get("testCases");
            
            if (testCasesRaw == null || testCasesRaw.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "error", "Test cases are required"
                ));
            }
            
            // Convert raw test cases to Assignment.TestCase objects
            List<Assignment.TestCase> testCases = testCasesRaw.stream()
                .map(tc -> {
                    Assignment.TestCase testCase = new Assignment.TestCase();
                    testCase.setInput((String) tc.get("input"));
                    testCase.setExpectedOutput((String) tc.get("expectedOutput"));
                    testCase.setDescription((String) tc.get("description"));
                    testCase.setPoints(tc.get("points") != null ? 
                        ((Number) tc.get("points")).intValue() : 10);
                    testCase.setHidden(tc.get("isHidden") != null ? 
                        (Boolean) tc.get("isHidden") : false);
                    return testCase;
                })
                .toList();
            
            // Execute code using Judge0
            List<Submission.TestResult> results = judge0Service.executeCode(
                code, language, testCases, timeLimit
            );
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "results", results
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
}
