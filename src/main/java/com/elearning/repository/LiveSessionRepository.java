package com.elearning.repository;

import com.elearning.model.LiveSession;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LiveSessionRepository extends MongoRepository<LiveSession, String> {
    List<LiveSession> findByCourseId(String courseId);
    List<LiveSession> findByCreatedBy(String userId);
    List<LiveSession> findByStatus(LiveSession.SessionStatus status);
    List<LiveSession> findByCourseIdAndStatus(String courseId, LiveSession.SessionStatus status);
    List<LiveSession> findByScheduledTimeBetween(LocalDateTime start, LocalDateTime end);
}
