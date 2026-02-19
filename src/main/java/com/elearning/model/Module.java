package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Module {
    private String id;
    
    private String title;
    
    private String description;
    
    private int orderIndex;
    
    private ModuleType type;
    
    private String videoUrl;
    
    private String youtubeVideoId;
    
    private String documentUrl;
    
    private String googleDriveFileId;
    
    private int durationMinutes;
    
    private List<Quiz> quizzes = new ArrayList<>();
    
    private List<Resource> resources = new ArrayList<>();
    
    public enum ModuleType {
        VIDEO, DOCUMENT, AUDIO, QUIZ
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quiz {
        private String id;
        private String question;
        private List<String> options;
        private int correctAnswerIndex;
        private int points;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Resource {
        private String title;
        private String url;
        private String type;
    }
}
