package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;
    
    @Indexed
    private String userId;
    
    private NotificationType type;
    
    private String title;
    
    private String message;
    
    private String relatedEntityId; // College ID, Course ID, etc.
    
    private String relatedEntityType; // "COLLEGE_MEMBERSHIP", "COURSE", etc.
    
    private boolean read = false;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime readAt;
    
    public enum NotificationType {
        MEMBERSHIP_APPROVED,
        MEMBERSHIP_REJECTED,
        COURSE_ENROLLMENT,
        COURSE_UPDATE,
        EXAM_SCHEDULED,
        EXAM_SUBMITTED,
        EXAM_RESULT,
        ASSIGNMENT,
        PROFILE_UPDATE,
        MEETING_SCHEDULED,
        SYSTEM_ANNOUNCEMENT,
        DISCUSSION_REPLY,
        CERTIFICATE_AVAILABLE
    }
}
