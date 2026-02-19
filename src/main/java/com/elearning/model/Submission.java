package com.elearning.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "submissions")
public class Submission {
    @Id
    private String id;
    private String assignmentId;
    private String studentId;
    private String studentName;
    private String content; // Text submission or file URL
    private List<String> fileUrls = new ArrayList<>();
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
    private SubmissionStatus status = SubmissionStatus.SUBMITTED;
    private Integer score;
    private String teacherFeedback;
    private String gradedBy;
    private LocalDateTime gradedAt;
    private List<PeerReview> peerReviews = new ArrayList<>();
    
    // Quiz-specific fields
    private List<Integer> quizAnswers = new ArrayList<>(); // Student's selected option indices
    private boolean autoGraded = false;
    
    // Code submission-specific fields
    private String programmingLanguage;
    private String code;
    private List<TestResult> testResults = new ArrayList<>();
    private int passedTests = 0;
    private int totalTests = 0;
    private String compilationError;
    private long executionTime; // milliseconds
    
    @Data
    public static class PeerReview {
        private String reviewerId;
        private String reviewerName;
        private int score;
        private String feedback;
        private LocalDateTime reviewedAt;
    }
    
    @Data
    public static class TestResult {
        private String input;
        private String expectedOutput;
        private String actualOutput;
        private boolean passed;
        private String error;
        private long executionTime; // milliseconds
        private int points;
    }
    
    public enum SubmissionStatus {
        SUBMITTED, GRADED, RETURNED, LATE, PENDING_PEER_REVIEW, AUTO_GRADED
    }
}
