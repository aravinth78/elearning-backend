package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.elearning.model.User.TeacherType;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "courses")
public class Course {
    @Id
    private String id;
    
    private String title;
    
    private String description;
    
    private String thumbnailUrl;
    
    private String bannerImageUrl;
    
    private String creatorId;
    
    private String creatorName;
    
    private CourseType courseType;
    
    private String category;
    
    private List<Module> modules = new ArrayList<>();
    
    private String certificateTemplateUrl;
    
    @JsonProperty("isPublished")
    private boolean isPublished = false;
    
    private int enrolledCount = 0;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    private List<String> tags = new ArrayList<>();
    
    private String youtubePlaylistId;
    
    // Separate Google Drive fields for videos and documents
    private String videoGoogleDriveFolderId;
    
    private String documentGoogleDriveFolderId;
    
    // Legacy field - kept for backward compatibility
    @Deprecated
    private String googleDriveFolderId;
    
    // Uploaded course documents
    private List<CourseDocument> courseDocuments = new ArrayList<>();
    
    private List<String> suggestedCertifications = new ArrayList<>();

    private CourseVisibility visibility = CourseVisibility.GLOBAL;

    private TargetAudience targetAudience = TargetAudience.BOTH;

    private List<String> targetCollegeIds = new ArrayList<>();

    private TeacherType createdByTeacherType = TeacherType.INDEPENDENT;
    
    // Advanced features
    private double averageRating = 0.0;
    
    private int totalReviews = 0;
    
    private int totalStudents = 0;
    
    private String language = "English";
    
    private String level = "Beginner"; // Beginner, Intermediate, Advanced
    
    private List<String> prerequisites = new ArrayList<>();
    
    private List<String> learningObjectives = new ArrayList<>();
    
    private boolean enableDiscussions = true;
    
    private boolean enableAssignments = true;
    
    private boolean enableLiveSessions = false;
    
    private String promotionalVideoUrl;
    
    public enum CourseType {
        VIDEO, DOCUMENT, MIXED
    }

    public enum CourseVisibility {
        GLOBAL,
        COLLEGE_ONLY
    }

    public enum TargetAudience {
        STUDENTS,
        TEACHERS,
        BOTH
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CourseDocument {
        private String id;
        private String title;
        private String fileName;
        private String fileUrl;
        private String fileType; // pdf, docx, pptx, etc.
        private long fileSizeBytes;
        private LocalDateTime uploadedAt;
        private String uploadedBy;
        
        public CourseDocument(String title, String fileName, String fileUrl, String fileType, long fileSizeBytes, String uploadedBy) {
            this.id = UUID.randomUUID().toString();
            this.title = title;
            this.fileName = fileName;
            this.fileUrl = fileUrl;
            this.fileType = fileType;
            this.fileSizeBytes = fileSizeBytes;
            this.uploadedAt = LocalDateTime.now();
            this.uploadedBy = uploadedBy;
        }
    }
}
