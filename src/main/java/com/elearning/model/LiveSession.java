package com.elearning.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "live_sessions")
public class LiveSession {
    @Id
    private String id;
    private String courseId;
    private String title;
    private String description;
    private LocalDateTime scheduledTime;
    private int durationMinutes;
    private String meetingUrl; // Zoom, Google Meet, etc.
    private String recordingUrl;
    private String createdBy;
    private String createdByName;
    private SessionStatus status = SessionStatus.SCHEDULED;
    private List<String> attendees = new ArrayList<>(); // User IDs who joined
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    
    public enum SessionStatus {
        SCHEDULED, LIVE, COMPLETED, CANCELLED
    }
}
