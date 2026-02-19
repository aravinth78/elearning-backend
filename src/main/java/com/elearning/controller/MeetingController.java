package com.elearning.controller;

import com.elearning.model.Meeting;
import com.elearning.model.User;
import com.elearning.service.MeetingService;
import com.elearning.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/meetings")
@CrossOrigin(origins = "*")
public class MeetingController {
    
    @Autowired
    private MeetingService meetingService;
    
    @Autowired
    private UserService userService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> createMeeting(@RequestBody Meeting meeting, Authentication authentication) {
        try {
            String userId = authentication.getName();
            User user = userService.getUserById(userId);
            
            // If this is a course-specific meeting, validate enrollment
            if (meeting.getCourseId() != null && !meeting.getCourseId().isEmpty()) {
                // Admin can create meetings in any course without enrollment
                if (user.getRole() != User.Role.ADMIN) {
                    // Teachers must be enrolled in the course
                    if (!user.getEnrolledCourses().contains(meeting.getCourseId())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(Map.of("error", "You must be enrolled in this course to create a meeting"));
                    }
                }
            }
            
            return ResponseEntity.ok(meetingService.createMeeting(meeting));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Meeting> getMeetingById(@PathVariable String id) {
        return ResponseEntity.ok(meetingService.getMeetingById(id));
    }
    
    @GetMapping
    public ResponseEntity<List<Meeting>> getAllMeetings() {
        return ResponseEntity.ok(meetingService.getAllMeetings());
    }
    
    @GetMapping("/upcoming")
    public ResponseEntity<List<Meeting>> getUpcomingMeetings() {
        return ResponseEntity.ok(meetingService.getUpcomingMeetings());
    }
    
    @GetMapping("/my-meetings")
    public ResponseEntity<List<Meeting>> getMyMeetings(Authentication authentication) {
        String userId = authentication.getName();
        return ResponseEntity.ok(meetingService.getMeetingsForUser(userId));
    }
    
    @GetMapping("/organizer/{organizerId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Meeting>> getMeetingsByOrganizer(@PathVariable String organizerId) {
        return ResponseEntity.ok(meetingService.getMeetingsByOrganizer(organizerId));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Meeting> updateMeeting(
            @PathVariable String id,
            @RequestBody Meeting meeting) {
        return ResponseEntity.ok(meetingService.updateMeeting(id, meeting));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteMeeting(@PathVariable String id) {
        meetingService.deleteMeeting(id);
        return ResponseEntity.ok(Map.of("message", "Meeting deleted successfully"));
    }
}
