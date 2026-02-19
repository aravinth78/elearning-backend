package com.elearning.service;

import com.elearning.model.LiveSession;
import com.elearning.repository.LiveSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LiveSessionService {
    
    private final LiveSessionRepository liveSessionRepository;
    
    public LiveSession createSession(LiveSession session) {
        session.setStatus(LiveSession.SessionStatus.SCHEDULED);
        return liveSessionRepository.save(session);
    }
    
    public LiveSession updateSession(String sessionId, LiveSession updatedSession) {
        LiveSession session = liveSessionRepository.findById(sessionId)
            .orElseThrow(() -> new RuntimeException("Session not found"));
        
        session.setTitle(updatedSession.getTitle());
        session.setDescription(updatedSession.getDescription());
        session.setScheduledTime(updatedSession.getScheduledTime());
        session.setDurationMinutes(updatedSession.getDurationMinutes());
        session.setMeetingUrl(updatedSession.getMeetingUrl());
        
        return liveSessionRepository.save(session);
    }
    
    public void deleteSession(String sessionId) {
        liveSessionRepository.deleteById(sessionId);
    }
    
    public LiveSession getSession(String sessionId) {
        return liveSessionRepository.findById(sessionId)
            .orElseThrow(() -> new RuntimeException("Session not found"));
    }
    
    public List<LiveSession> getCourseSession(String courseId) {
        return liveSessionRepository.findByCourseId(courseId);
    }
    
    public List<LiveSession> getTeacherSessions(String teacherId) {
        return liveSessionRepository.findByCreatedBy(teacherId);
    }
    
    public List<LiveSession> getUpcomingSessions(String courseId) {
        return liveSessionRepository.findByCourseIdAndStatus(courseId, LiveSession.SessionStatus.SCHEDULED);
    }
    
    public LiveSession startSession(String sessionId) {
        LiveSession session = getSession(sessionId);
        
        session.setStatus(LiveSession.SessionStatus.LIVE);
        session.setStartedAt(LocalDateTime.now());
        
        return liveSessionRepository.save(session);
    }
    
    public LiveSession endSession(String sessionId, String recordingUrl) {
        LiveSession session = getSession(sessionId);
        
        session.setStatus(LiveSession.SessionStatus.COMPLETED);
        session.setEndedAt(LocalDateTime.now());
        session.setRecordingUrl(recordingUrl);
        
        return liveSessionRepository.save(session);
    }
    
    public LiveSession cancelSession(String sessionId) {
        LiveSession session = getSession(sessionId);
        
        session.setStatus(LiveSession.SessionStatus.CANCELLED);
        
        return liveSessionRepository.save(session);
    }
    
    public LiveSession joinSession(String sessionId, String userId) {
        LiveSession session = getSession(sessionId);
        
        if (!session.getAttendees().contains(userId)) {
            session.getAttendees().add(userId);
            return liveSessionRepository.save(session);
        }
        
        return session;
    }
    
    public List<LiveSession> getSessionsInTimeRange(LocalDateTime start, LocalDateTime end) {
        return liveSessionRepository.findByScheduledTimeBetween(start, end);
    }
}
