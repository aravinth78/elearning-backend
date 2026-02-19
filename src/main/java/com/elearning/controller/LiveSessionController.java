package com.elearning.controller;

import com.elearning.model.LiveSession;
import com.elearning.service.LiveSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/live-sessions")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class LiveSessionController {
    
    private final LiveSessionService liveSessionService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<LiveSession> createSession(@RequestBody LiveSession session, Principal principal) {
        session.setCreatedBy(principal.getName());
        LiveSession savedSession = liveSessionService.createSession(session);
        return ResponseEntity.ok(savedSession);
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<LiveSession> updateSession(@PathVariable String id, @RequestBody LiveSession session) {
        LiveSession updatedSession = liveSessionService.updateSession(id, session);
        return ResponseEntity.ok(updatedSession);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Void> deleteSession(@PathVariable String id) {
        liveSessionService.deleteSession(id);
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<LiveSession> getSession(@PathVariable String id) {
        LiveSession session = liveSessionService.getSession(id);
        return ResponseEntity.ok(session);
    }
    
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<LiveSession>> getCourseSession(@PathVariable String courseId) {
        List<LiveSession> sessions = liveSessionService.getCourseSession(courseId);
        return ResponseEntity.ok(sessions);
    }
    
    @GetMapping("/course/{courseId}/upcoming")
    public ResponseEntity<List<LiveSession>> getUpcomingSessions(@PathVariable String courseId) {
        List<LiveSession> sessions = liveSessionService.getUpcomingSessions(courseId);
        return ResponseEntity.ok(sessions);
    }
    
    @GetMapping("/teacher")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<LiveSession>> getTeacherSessions(Principal principal) {
        List<LiveSession> sessions = liveSessionService.getTeacherSessions(principal.getName());
        return ResponseEntity.ok(sessions);
    }
    
    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<LiveSession> startSession(@PathVariable String id) {
        LiveSession session = liveSessionService.startSession(id);
        return ResponseEntity.ok(session);
    }
    
    @PostMapping("/{id}/end")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<LiveSession> endSession(@PathVariable String id, @RequestBody Map<String, String> data) {
        String recordingUrl = data.getOrDefault("recordingUrl", "");
        LiveSession session = liveSessionService.endSession(id, recordingUrl);
        return ResponseEntity.ok(session);
    }
    
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<LiveSession> cancelSession(@PathVariable String id) {
        LiveSession session = liveSessionService.cancelSession(id);
        return ResponseEntity.ok(session);
    }
    
    @PostMapping("/{id}/join")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LiveSession> joinSession(@PathVariable String id, Principal principal) {
        LiveSession session = liveSessionService.joinSession(id, principal.getName());
        return ResponseEntity.ok(session);
    }
}
