package com.elearning.service;

import com.elearning.model.Meeting;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.repository.MeetingRepository;
import com.elearning.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MeetingService {
    
    @Autowired
    private MeetingRepository meetingRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private NotificationService notificationService;
    
    public Meeting createMeeting(Meeting meeting) {
        meeting.setCreatedAt(LocalDateTime.now());
        meeting.setUpdatedAt(LocalDateTime.now());
        
        Meeting saved = meetingRepository.save(meeting);
        
        // Notify targeted users
        notifyUsersAboutMeeting(saved);
        
        return saved;
    }
    
    public Meeting getMeetingById(String id) {
        return meetingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Meeting not found"));
    }
    
    public List<Meeting> getAllMeetings() {
        return meetingRepository.findAll();
    }
    
    public List<Meeting> getUpcomingMeetings() {
        return meetingRepository.findByScheduledTimeAfter(LocalDateTime.now());
    }
    
    public List<Meeting> getMeetingsByOrganizer(String organizerId) {
        return meetingRepository.findByOrganizerId(organizerId);
    }
    
    public List<Meeting> getMeetingsForUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<Meeting> allMeetings = getUpcomingMeetings();
        
        return allMeetings.stream()
                .filter(meeting -> isUserTargeted(meeting, user))
                .collect(Collectors.toList());
    }
    
    private boolean isUserTargeted(Meeting meeting, User user) {
        // Check if meeting is for specific users
        if (!meeting.getSpecificUserIds().isEmpty()) {
            return meeting.getSpecificUserIds().contains(user.getId());
        }
        
        // Check role targeting
        if (meeting.getTargetRole() == Meeting.TargetRole.STUDENTS && user.getRole() != User.Role.STUDENT) {
            return false;
        }
        if (meeting.getTargetRole() == Meeting.TargetRole.TEACHERS && user.getRole() != User.Role.TEACHER) {
            return false;
        }
        
        // Check college targeting
        if (!meeting.getTargetCollegeIds().isEmpty()) {
            if (user.getCollegeId() == null) {
                return false;
            }
            return meeting.getTargetCollegeIds().contains(user.getCollegeId()) ||
                   meeting.getTargetCollegeIds().contains(user.getCollegeDisplayName());
        }
        
        return true;
    }
    
    public Meeting updateMeeting(String id, Meeting meetingDetails) {
        Meeting meeting = getMeetingById(id);
        
        if (meetingDetails.getTitle() != null) {
            meeting.setTitle(meetingDetails.getTitle());
        }
        if (meetingDetails.getDescription() != null) {
            meeting.setDescription(meetingDetails.getDescription());
        }
        if (meetingDetails.getMeetingLink() != null) {
            meeting.setMeetingLink(meetingDetails.getMeetingLink());
        }
        if (meetingDetails.getScheduledTime() != null) {
            meeting.setScheduledTime(meetingDetails.getScheduledTime());
        }
        if (meetingDetails.getDurationMinutes() > 0) {
            meeting.setDurationMinutes(meetingDetails.getDurationMinutes());
        }
        
        meeting.setUpdatedAt(LocalDateTime.now());
        
        return meetingRepository.save(meeting);
    }
    
    public void deleteMeeting(String id) {
        meetingRepository.deleteById(id);
    }
    
    private void notifyUsersAboutMeeting(Meeting meeting) {
        List<User> targetUsers;
        
        // If specific users are targeted
        if (!meeting.getSpecificUserIds().isEmpty()) {
            targetUsers = userRepository.findAllById(meeting.getSpecificUserIds());
        } else {
            // Get all users matching criteria
            List<User> allUsers = userRepository.findAll();
            targetUsers = allUsers.stream()
                    .filter(user -> isUserTargeted(meeting, user))
                    .collect(Collectors.toList());
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");
        String formattedDate = meeting.getScheduledTime().format(formatter);
        
        for (User user : targetUsers) {
            notificationService.createNotification(
                user.getId(),
                Notification.NotificationType.MEETING_SCHEDULED,
                "Meeting Scheduled: " + meeting.getTitle(),
                "A meeting has been scheduled on " + formattedDate + ". " +
                "Duration: " + meeting.getDurationMinutes() + " minutes. " +
                (meeting.getMeetingLink() != null ? "Join link: " + meeting.getMeetingLink() : ""),
                meeting.getId(),
                "MEETING"
            );
        }
        
        System.out.println("Meeting scheduled and " + targetUsers.size() + " users notified");
    }
}
