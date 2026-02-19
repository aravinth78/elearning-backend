package com.elearning.service;

import com.elearning.model.College;
import com.elearning.model.CollegeMembership;
import com.elearning.model.User;
import com.elearning.model.User.AffiliationType;
import com.elearning.model.User.Role;
import com.elearning.model.User.TeacherType;
import com.elearning.model.Notification;
import com.elearning.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private CollegeService collegeService;
    
    public User getUserById(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        System.out.println("=== GET USER BY ID ===");
        System.out.println("User ID: " + user.getId());
        System.out.println("Email: " + user.getEmail());
        System.out.println("Role: " + user.getRole());
        System.out.println("College ID: " + user.getCollegeId());
        System.out.println("College Display Name: " + user.getCollegeDisplayName());
        System.out.println("Affiliation Type: " + user.getAffiliationType());
        System.out.println("Teacher Type: " + user.getTeacherType());
        System.out.println("=====================");
        
        return user;
    }
    
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
    
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    
    public List<User> getUsersByRole(User.Role role) {
        return userRepository.findByRole(role);
    }
    
    public User updateUser(String id, User userDetails) {
        User user = getUserById(id);
        
        boolean profileUpdated = false;
        StringBuilder updateMessage = new StringBuilder("Your profile has been updated by admin: ");
        
        System.out.println("=== UPDATING USER ===");
        System.out.println("User ID: " + id);
        System.out.println("Current College: " + user.getCollegeId() + " (" + user.getCollegeDisplayName() + ")");
        System.out.println("New College: " + userDetails.getCollegeId());
        
        if (userDetails.getFullName() != null && !userDetails.getFullName().equals(user.getFullName())) {
            user.setFullName(userDetails.getFullName());
            profileUpdated = true;
            updateMessage.append("Name, ");
        }
        if (userDetails.getPhoneNumber() != null && !userDetails.getPhoneNumber().equals(user.getPhoneNumber())) {
            user.setPhoneNumber(userDetails.getPhoneNumber());
        }
        if (userDetails.getBio() != null && !userDetails.getBio().equals(user.getBio())) {
            user.setBio(userDetails.getBio());
        }
        if (userDetails.getPreferences() != null) {
            user.setPreferences(userDetails.getPreferences());
        }
        if (userDetails.getProfilePicture() != null && !userDetails.getProfilePicture().equals(user.getProfilePicture())) {
            user.setProfilePicture(userDetails.getProfilePicture());
        }
        if (userDetails.getRole() != null && !userDetails.getRole().equals(user.getRole())) {
            user.setRole(userDetails.getRole());
            profileUpdated = true;
            updateMessage.append("Role changed to ").append(userDetails.getRole()).append(", ");
        }
        if (userDetails.getEmail() != null && !userDetails.getEmail().equals(user.getEmail())) {
            user.setEmail(userDetails.getEmail());
            profileUpdated = true;
            updateMessage.append("Email, ");
        }
        
        // Handle collegeId updates - allow null to clear college association
        // CRITICAL: Admin users should NEVER have college association
        if (user.getRole() == Role.ADMIN || userDetails.getRole() == Role.ADMIN) {
            user.setCollegeId(null);
            user.setCollegeDisplayName(null);
            user.setAffiliationType(AffiliationType.INDEPENDENT);
            System.out.println("✅ Admin user - college association removed");
        } else if (userDetails.getCollegeId() != null && !userDetails.getCollegeId().equals(user.getCollegeId())) {
            user.setCollegeId(userDetails.getCollegeId());
            // Update college display name when college is assigned
            try {
                College college = collegeService.getCollegeById(userDetails.getCollegeId());
                user.setCollegeDisplayName(college.getName());
                
                // IMPORTANT: Set affiliation and teacher type for college access
                user.setAffiliationType(AffiliationType.COLLEGE);
                if (user.getRole() == Role.TEACHER) {
                    user.setTeacherType(TeacherType.COLLEGE_FACULTY);
                }
                
                profileUpdated = true;
                updateMessage.append("College assignment (" + college.getName() + "), ");
                System.out.println("✅ College updated: " + userDetails.getCollegeId() + " -> " + college.getName());
                System.out.println("   AffiliationType: " + user.getAffiliationType());
                System.out.println("   TeacherType: " + user.getTeacherType());
            } catch (Exception e) {
                // If college not found, still update the ID but leave name null
                user.setCollegeDisplayName(null);
                profileUpdated = true;
                updateMessage.append("College ID updated, ");
                System.err.println("❌ College not found: " + userDetails.getCollegeId());
            }
        } else if (userDetails.getCollegeId() == null && user.getCollegeId() != null) {
            // Explicitly removing college
            user.setCollegeId(null);
            user.setCollegeDisplayName(null);
            user.setAffiliationType(AffiliationType.INDEPENDENT);
            if (user.getRole() == Role.TEACHER) {
                user.setTeacherType(TeacherType.INDEPENDENT);
            }
            profileUpdated = true;
            updateMessage.append("College removed, ");
            System.out.println("✅ College removed - user is now INDEPENDENT");
        }
        
        System.out.println("Profile updated: " + profileUpdated);
        System.out.println("===================");
        
        user.setUpdatedAt(LocalDateTime.now());
        User savedUser = userRepository.save(user);
        
        // Verify the save was successful
        System.out.println("=== USER SAVED TO DATABASE ===");
        System.out.println("Saved User ID: " + savedUser.getId());
        System.out.println("Saved College ID: " + savedUser.getCollegeId());
        System.out.println("Saved College Display Name: " + savedUser.getCollegeDisplayName());
        System.out.println("Saved Affiliation Type: " + savedUser.getAffiliationType());
        System.out.println("Saved Teacher Type: " + savedUser.getTeacherType());
        System.out.println("Saved Role: " + savedUser.getRole());
        System.out.println("==============================");
        
        // Send notification to user about profile update
        if (profileUpdated) {
            String finalMessage = updateMessage.toString().replaceAll(", $", "");
            try {
                System.out.println("=== CREATING NOTIFICATION ===");
                System.out.println("User ID: " + savedUser.getId());
                System.out.println("Message: " + finalMessage);
                
                Notification notification = notificationService.createNotification(
                    savedUser.getId(),
                    Notification.NotificationType.PROFILE_UPDATE,
                    "Profile Updated by Admin",
                    finalMessage + ". Please review your updated profile.",
                    savedUser.getId(),
                    "USER"
                );
                
                System.out.println("✅ Notification created successfully!");
                System.out.println("Notification ID: " + notification.getId());
                System.out.println("User ID: " + notification.getUserId());
                System.out.println("Title: " + notification.getTitle());
                System.out.println("Message: " + notification.getMessage());
                System.out.println("Read status: " + notification.isRead());
                System.out.println("Created at: " + notification.getCreatedAt());
                System.out.println("============================");
            } catch (Exception e) {
                System.err.println("❌ Failed to create notification!");
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        return savedUser;
    }
    
    public void deleteUser(String id) {
        userRepository.deleteById(id);
    }
    
    public void enrollCourse(String userId, String courseId) {
        User user = getUserById(userId);
        if (!user.getEnrolledCourses().contains(courseId)) {
            user.getEnrolledCourses().add(courseId);
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }
    }
    
    public void unenrollCourse(String userId, String courseId) {
        User user = getUserById(userId);
        if (user.getEnrolledCourses().contains(courseId)) {
            user.getEnrolledCourses().remove(courseId);
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }
    }
    
    public void addCreatedCourse(String userId, String courseId) {
        User user = getUserById(userId);
        if (!user.getCreatedCourses().contains(courseId)) {
            user.getCreatedCourses().add(courseId);
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }
    }

    public User markPendingCollegeMembership(String userId, String membershipId) {
        User user = getUserById(userId);
        user.setPendingCollegeMembershipId(membershipId);
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public User applyCollegeMembership(String userId, College college, CollegeMembership membership) {
        User user = getUserById(userId);
        user.setCollegeMembershipId(membership.getId());
        user.setPendingCollegeMembershipId(null);
        user.setCollegeId(college.getId());
        user.setCollegeDisplayName(college.getName());
        user.setAffiliationType(AffiliationType.COLLEGE);
        if (user.getRole() == User.Role.TEACHER) {
            user.setTeacherType(TeacherType.COLLEGE_FACULTY);
        }
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public User clearPendingCollegeMembership(String userId, String membershipId) {
        User user = getUserById(userId);
        if (membershipId != null && membershipId.equals(user.getPendingCollegeMembershipId())) {
            user.setPendingCollegeMembershipId(null);
        }
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }
}
