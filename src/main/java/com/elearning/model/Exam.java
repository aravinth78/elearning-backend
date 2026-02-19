package com.elearning.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "exams")
public class Exam {
    @Id
    private String id;
    
    private String title;
    
    private String description;
    
    private String courseId;
    
    private String courseName; // Display name for the associated course
    
    private String creatorId;
    
    private String creatorName;
    
    private List<String> targetCollegeIds = new ArrayList<>(); // College-specific targeting
    
    private ExamType type;
    
    private double fee;
    
    private String couponCode; // Optional coupon for free access
    
    private int durationMinutes;
    
    private LocalDateTime scheduledAt;
    
    private LocalDateTime scheduledEndTime;
    
    private String examLink;
    
    private String meetLink;
    
    private List<Question> questions = new ArrayList<>();
    
    private int passingScore;
    
    private int totalMarks;
    
    private boolean isPublished = false; // Results published
    
    private boolean isActive = true; // Exam enabled
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt;
    
    public enum ExamType {
        INTERNAL, EXTERNAL_CERTIFICATION
    }
    
    public enum QuestionType {
        QUIZ,           // Multiple choice - auto-graded
        CODING,         // Code submission - auto-graded
        TEXT            // Text answer - manual grading
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Question {
        private String id = java.util.UUID.randomUUID().toString();
        private QuestionType type;
        private String questionText;
        private int points;
        
        // For QUIZ type
        private List<String> options;
        private int correctAnswerIndex;
        private String explanation;
        
        // For CODING type
        private List<String> allowedLanguages; // e.g., ["java", "python", "javascript"]
        private List<TestCase> testCases;
        
        // For TEXT type (no additional fields - manual grading)
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TestCase {
        private String input;
        private String expectedOutput;
        @JsonProperty("isHidden")
        private boolean isHidden; // Hidden test cases not shown to student
    }
}
