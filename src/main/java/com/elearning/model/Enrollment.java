package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "enrollments")
public class Enrollment {
    @Id
    private String id;
    
    private String userId;
    
    private String courseId;
    
    private EnrollmentStatus status;
    
    private LocalDateTime enrolledAt = LocalDateTime.now();
    
    private LocalDateTime completedAt;
    
    private int progressPercentage = 0;
    
    private Map<String, ModuleProgress> moduleProgress = new HashMap<>();
    
    private List<String> completedModules = new ArrayList<>();
    
    private List<String> skippedModules = new ArrayList<>();
    
    private boolean skillTestTaken = false;
    
    private int skillTestScore = 0;
    
    private String certificateId;
    
    private boolean certificateIssued = false;
    
    public enum EnrollmentStatus {
        ACTIVE, COMPLETED, DROPPED
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModuleProgress {
        private boolean completed;
        private int videoProgressSeconds;
        private int quizScore;
        private LocalDateTime lastAccessedAt;
        private boolean quizPassed;
        private LocalDateTime quizCompletedAt;
    }
}
