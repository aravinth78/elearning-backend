package com.elearning.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "meetings")
public class Meeting {
    
    @Id
    private String id;
    private String title;
    private String description;
    private String meetingLink; // Zoom/Google Meet/Teams link
    
    // Organizer
    private String organizerId;
    private String organizerName;
    
    // Course association (null for general meetings, courseId for course-specific meetings)
    private String courseId;
    private String courseName;
    
    // Scheduling
    private LocalDateTime scheduledTime;
    private int durationMinutes;
    
    // Target audience
    private TargetRole targetRole;
    private List<String> targetCollegeIds = new ArrayList<>(); // Empty = all colleges
    private List<String> specificUserIds = new ArrayList<>();  // Empty = all users of target role
    
    // Metadata
    private boolean isActive = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public enum TargetRole {
        ALL,        // All users (students + teachers)
        STUDENTS,   // Only students
        TEACHERS    // Only teachers
    }
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getMeetingLink() { return meetingLink; }
    public void setMeetingLink(String meetingLink) { this.meetingLink = meetingLink; }
    
    public String getOrganizerId() { return organizerId; }
    public void setOrganizerId(String organizerId) { this.organizerId = organizerId; }
    
    public String getOrganizerName() { return organizerName; }
    public void setOrganizerName(String organizerName) { this.organizerName = organizerName; }
    
    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }
    
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    
    public LocalDateTime getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(LocalDateTime scheduledTime) { this.scheduledTime = scheduledTime; }
    
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    
    public TargetRole getTargetRole() { return targetRole; }
    public void setTargetRole(TargetRole targetRole) { this.targetRole = targetRole; }
    
    public List<String> getTargetCollegeIds() { return targetCollegeIds; }
    public void setTargetCollegeIds(List<String> targetCollegeIds) { this.targetCollegeIds = targetCollegeIds; }
    
    public List<String> getSpecificUserIds() { return specificUserIds; }
    public void setSpecificUserIds(List<String> specificUserIds) { this.specificUserIds = specificUserIds; }
    
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
