package com.elearning.repository;

import com.elearning.model.Meeting;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MeetingRepository extends MongoRepository<Meeting, String> {
    List<Meeting> findByOrganizerId(String organizerId);
    List<Meeting> findByScheduledTimeAfter(LocalDateTime time);
    List<Meeting> findByScheduledTimeBetween(LocalDateTime start, LocalDateTime end);
    List<Meeting> findByTargetRole(Meeting.TargetRole targetRole);
}
