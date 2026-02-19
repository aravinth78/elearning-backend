package com.elearning.service;

import com.elearning.model.Course;
import com.elearning.model.Course.CourseVisibility;
import com.elearning.model.Course.TargetAudience;
import com.elearning.model.Enrollment;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.model.Badge;
import com.elearning.model.Certificate;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.repository.CertificateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@Service
public class EnrollmentService {
    
    @Autowired
    private EnrollmentRepository enrollmentRepository;
    
    @Autowired
    private CourseService courseService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private CertificateService certificateService;
    
    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private CollegeMembershipService collegeMembershipService;

    @Autowired
    private BadgeService badgeService;
    
    @Autowired
    private NotificationService notificationService;
    
    public Enrollment enrollStudent(String userId, String courseId) {
        User user = userService.getUserById(userId);
        Course course = courseService.getCourseById(courseId);
        validateEnrollmentPermissions(user, course);

        if (enrollmentRepository.findByUserIdAndCourseId(userId, courseId).isPresent()) {
            throw new RuntimeException("Already enrolled in this course");
        }
        
        Enrollment enrollment = new Enrollment();
        enrollment.setUserId(userId);
        enrollment.setCourseId(courseId);
        enrollment.setStatus(Enrollment.EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setModuleProgress(new HashMap<>());
        
        Enrollment savedEnrollment = enrollmentRepository.save(enrollment);
        
        userService.enrollCourse(userId, courseId);
        courseService.incrementEnrollment(courseId);
        
        // Send enrollment confirmation notification to student
        notificationService.createNotification(
            userId,
            Notification.NotificationType.COURSE_ENROLLMENT,
            "🎉 Successfully Enrolled!",
            "You have been enrolled in the course '" + course.getTitle() + "'. Start learning now!",
            courseId,
            "COURSE"
        );
        
        return savedEnrollment;
    }
    
    public Enrollment getEnrollment(String userId, String courseId) {
        return enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseThrow(() -> new RuntimeException("Enrollment not found"));
    }
    
    public List<Enrollment> getUserEnrollments(String userId) {
        return enrollmentRepository.findByUserId(userId);
    }
    
    public List<Enrollment> getCourseEnrollments(String courseId) {
        return enrollmentRepository.findByCourseId(courseId);
    }
    
    public Enrollment updateProgress(String userId, String courseId, String moduleId,
                                    boolean completed, int videoProgress,
                                    Integer quizScore, Boolean quizPassed) {
        Enrollment enrollment = getEnrollment(userId, courseId);
        Course course = courseService.getCourseById(courseId);
        
        com.elearning.model.Module targetModule = course.getModules().stream()
                .filter(module -> module.getId().equals(moduleId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Module not found"));
        boolean moduleHasQuiz = targetModule.getQuizzes() != null && !targetModule.getQuizzes().isEmpty();
        
        Enrollment.ModuleProgress moduleProgress = enrollment.getModuleProgress()
                .getOrDefault(moduleId, new Enrollment.ModuleProgress());
        
        moduleProgress.setVideoProgressSeconds(videoProgress);
        moduleProgress.setLastAccessedAt(LocalDateTime.now());
        if (quizScore != null) {
            moduleProgress.setQuizScore(quizScore);
        }
        if (quizPassed != null) {
            moduleProgress.setQuizPassed(quizPassed);
            if (quizPassed) {
                moduleProgress.setQuizCompletedAt(LocalDateTime.now());
                
                // Award PERFECT_QUIZ badge for 100% score
                if (quizScore != null && quizScore == 100) {
                    badgeService.awardBadge(userId, Badge.BadgeType.PERFECT_QUIZ, courseId);
                }
            }
        }
        boolean allowCompletion = completed;
        if (moduleHasQuiz) {
            allowCompletion = quizPassed != null && quizPassed;
        }
        moduleProgress.setCompleted(allowCompletion);
        
        enrollment.getModuleProgress().put(moduleId, moduleProgress);
        
        if (allowCompletion && !enrollment.getCompletedModules().contains(moduleId)) {
            enrollment.getCompletedModules().add(moduleId);
        }
        
        int totalModules = course.getModules().size();
        int completedCount = enrollment.getCompletedModules().size() + enrollment.getSkippedModules().size();
        if (totalModules > 0) {
            enrollment.setProgressPercentage((completedCount * 100) / totalModules);
        } else {
            enrollment.setProgressPercentage(100);
        }
        
        if (completedCount >= totalModules && !enrollment.isCertificateIssued()) {
            enrollment.setStatus(Enrollment.EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(LocalDateTime.now());
            certificateService.generateCertificate(userId, courseId);
            enrollment.setCertificateIssued(true);
            
            // Award course completion badges
            long userCompletedCourses = enrollmentRepository.countByUserIdAndStatus(
                userId, 
                Enrollment.EnrollmentStatus.COMPLETED
            );
            badgeService.checkAndAwardCourseCompletionBadges(userId, (int) userCompletedCourses);
            
            // Award COURSE_COMPLETED badge for this specific course
            badgeService.awardBadge(userId, Badge.BadgeType.COURSE_COMPLETED, courseId);
        }
        
        return enrollmentRepository.save(enrollment);
    }
    
    public Enrollment submitSkillTest(String userId, String courseId, int score, List<String> modulesToSkip) {
        Enrollment enrollment = getEnrollment(userId, courseId);
        
        enrollment.setSkillTestTaken(true);
        enrollment.setSkillTestScore(score);
        
        if (score >= 70) {
            enrollment.getSkippedModules().addAll(modulesToSkip);
            
            Course course = courseService.getCourseById(courseId);
            int totalModules = course.getModules().size();
            int completedCount = enrollment.getCompletedModules().size() + enrollment.getSkippedModules().size();
            enrollment.setProgressPercentage((completedCount * 100) / totalModules);
        }
        
        return enrollmentRepository.save(enrollment);
    }

    private void validateEnrollmentPermissions(User user, Course course) {
        TargetAudience audience = course.getTargetAudience() != null ? course.getTargetAudience() : TargetAudience.BOTH;
        if (audience == TargetAudience.STUDENTS && user.getRole() != User.Role.STUDENT && user.getRole() != User.Role.ADMIN) {
            throw new RuntimeException("This course is restricted to students");
        }
        if (audience == TargetAudience.TEACHERS && user.getRole() == User.Role.STUDENT) {
            throw new RuntimeException("This course is restricted to teachers");
        }

        CourseVisibility visibility = course.getVisibility() != null ? course.getVisibility() : CourseVisibility.GLOBAL;
        if (visibility == CourseVisibility.COLLEGE_ONLY) {
            if (user.getCollegeId() == null) {
                throw new RuntimeException("Only verified college members can enroll in this course");
            }
            // LEGACY SUPPORT: Check BOTH college ID (new) AND college name (old)
            boolean allowedCollege = course.getTargetCollegeIds() != null && 
                                    (course.getTargetCollegeIds().contains(user.getCollegeId()) ||
                                     course.getTargetCollegeIds().contains(user.getCollegeDisplayName()));
            if (!allowedCollege) {
                throw new RuntimeException("This course is not available for your college");
            }
            // Accept EITHER admin-assigned college OR approved membership
            boolean isAdminAssigned = user.getCollegeDisplayName() != null && !user.getCollegeDisplayName().isEmpty();
            boolean hasApprovedMembership = collegeMembershipService.hasApprovedMembership(user.getId(), user.getCollegeId());
            if (!isAdminAssigned && !hasApprovedMembership) {
                throw new RuntimeException("Your college membership is still pending approval");
            }
        }
    }
    
    /**
     * Unenroll a student from a course (used by teachers/admins)
     */
    public void unenrollStudent(String userId, String courseId) {
        Enrollment enrollment = enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseThrow(() -> new RuntimeException("Enrollment not found"));
        
        // Remove the enrollment
        enrollmentRepository.delete(enrollment);
        
        // Update user's enrolled courses
        userService.unenrollCourse(userId, courseId);
        
        // Decrement course enrollment count
        courseService.decrementEnrollment(courseId);
        
        // Get course and user details for notification
        Course course = courseService.getCourseById(courseId);
        
        // Send notification to the student
        notificationService.createNotification(
            userId,
            Notification.NotificationType.COURSE_UPDATE,
            "Course Enrollment Removed",
            "You have been unenrolled from the course '" + course.getTitle() + "' by the instructor.",
            courseId,
            "COURSE"
        );
    }
    
    /**
     * Get detailed enrollment info including user details and progress
     */
    public List<Map<String, Object>> getCourseEnrollmentsWithDetails(String courseId) {
        System.out.println("=== GET COURSE ENROLLMENTS DETAILED ===");
        System.out.println("Course ID: " + courseId);
        
        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(courseId);
        System.out.println("Found " + enrollments.size() + " enrollments for this course");
        
        Course course = courseService.getCourseById(courseId);
        List<Map<String, Object>> detailedEnrollments = new ArrayList<>();
        
        for (Enrollment enrollment : enrollments) {
            Map<String, Object> details = new HashMap<>();
            details.put("enrollment", enrollment);
            
            // Calculate overall progress
            int totalModules = course.getModules() != null ? course.getModules().size() : 0;
            int completedModules = 0;
            if (enrollment.getModuleProgress() != null && totalModules > 0) {
                for (Enrollment.ModuleProgress mp : enrollment.getModuleProgress().values()) {
                    if (mp.isCompleted()) {
                        completedModules++;
                    }
                }
            }
            double progressPercentage = totalModules > 0 ? (completedModules * 100.0 / totalModules) : 0;
            details.put("progressPercentage", Math.round(progressPercentage));
            details.put("completedModules", completedModules);
            details.put("totalModules", totalModules);
            
            try {
                System.out.println("Processing enrollment for user: " + enrollment.getUserId());
                User user = userService.getUserById(enrollment.getUserId());
                
                details.put("user", Map.of(
                    "id", user.getId(),
                    "fullName", user.getFullName() != null ? user.getFullName() : "Unknown",
                    "email", user.getEmail() != null ? user.getEmail() : "",
                    "role", user.getRole() != null ? user.getRole().toString() : "STUDENT"
                ));
                
                // Check if student has certificate for this course
                java.util.Optional<Certificate> certificateOpt = certificateRepository.findByUserIdAndCourseId(
                    enrollment.getUserId(), courseId);
                details.put("hasCertificate", certificateOpt.isPresent());
                details.put("certificate", certificateOpt.orElse(null));
                
            } catch (Exception e) {
                System.err.println("Error getting user details for enrollment: " + e.getMessage());
                // Include enrollment even if user is deleted - show with placeholder info
                details.put("user", Map.of(
                    "id", enrollment.getUserId(),
                    "fullName", "Deleted User",
                    "email", "User account deleted",
                    "role", "UNKNOWN"
                ));
                details.put("hasCertificate", false);
                details.put("certificate", null);
                details.put("userDeleted", true);
            }
            
            detailedEnrollments.add(details);
            System.out.println("Added enrollment to results. Total so far: " + detailedEnrollments.size());
        }
        
        System.out.println("=== RETURNING " + detailedEnrollments.size() + " DETAILED ENROLLMENTS ===");
        return detailedEnrollments;
    }
}
