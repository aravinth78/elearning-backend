package com.elearning.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "assignments")
public class Assignment {
    @Id
    private String id;
    private String courseId;
    private String moduleId;
    private String title;
    private String description;
    private String instructions;
    private LocalDateTime dueDate;
    private int maxScore = 100;
    private AssignmentType type = AssignmentType.FILE_UPLOAD;
    private LocalDateTime createdAt;
    private String createdBy;
    private boolean allowLateSubmission = false;
    private boolean enablePeerReview = false;
    private int peerReviewCount = 3; // Number of peers to review
    
    // Quiz-specific fields
    private List<QuizQuestion> quizQuestions = new ArrayList<>();
    private int passingScore = 60; // Percentage required to pass
    
    // Code assignment-specific fields
    private List<TestCase> testCases = new ArrayList<>();
    private List<String> allowedLanguages = new ArrayList<>(); // e.g., ["java", "python", "javascript"]
    private int timeLimit = 5; // seconds for code execution
    private int memoryLimit = 256; // MB
    private String starterCode; // Optional starter code template
    
    public enum AssignmentType {
        FILE_UPLOAD, TEXT, CODE, QUIZ
    }
    
    @Data
    public static class QuizQuestion {
        private String question;
        private List<String> options; // Multiple choice options
        private int correctOptionIndex; // Index of correct answer (0-based)
        private int points = 1; // Points for this question
        private String explanation; // Optional explanation shown after submission
    }
    
    @Data
    public static class TestCase {
        private String input;
        private String expectedOutput;
        @JsonProperty("isHidden")
        private boolean isHidden = false; // Hidden test cases not shown to students
        private int points = 1;
        private String description; // Description of what this test case checks
    }
}
