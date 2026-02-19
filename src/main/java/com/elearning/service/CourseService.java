package com.elearning.service;

import com.elearning.dto.QuizRequest;
import com.elearning.model.Course;
import com.elearning.model.Course.CourseVisibility;
import com.elearning.model.Course.TargetAudience;
import com.elearning.model.Enrollment;
import com.elearning.model.Module;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.model.User.AffiliationType;
import com.elearning.model.User.Role;
import com.elearning.model.User.TeacherType;
import com.elearning.repository.CourseRepository;
import com.elearning.repository.EnrollmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CourseService {
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private YoutubeService youtubeService;

    @Autowired
    private CollegeMembershipService collegeMembershipService;
    
    @Autowired
    private GroqService groqService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private EnrollmentRepository enrollmentRepository;
    
    public Course createCourse(Course course) {
        course.setCreatedAt(LocalDateTime.now());
        course.setUpdatedAt(LocalDateTime.now());
        enforceCreatorRules(course);
        
        String playlistId = normalizePlaylistId(course.getYoutubePlaylistId());
        if (playlistId != null) {
            course.setYoutubePlaylistId(playlistId);
            List<Module> modules = youtubeService.getPlaylistModules(playlistId);
            
            // Auto-generate quizzes for each video module from playlist
            for (Module module : modules) {
                if (module.getType() == Module.ModuleType.VIDEO) {
                    try {
                        // Add small delay to avoid API rate limits
                        Thread.sleep(1000);
                        
                        List<Module.Quiz> generatedQuizzes = groqService.generateQuizQuestions(
                            module.getTitle(), 
                            module.getDescription()
                        );
                        if (generatedQuizzes != null && !generatedQuizzes.isEmpty()) {
                            module.setQuizzes(generatedQuizzes);
                            System.out.println("Auto-generated " + generatedQuizzes.size() + " quiz questions for module: " + module.getTitle());
                        } else {
                            System.out.println("No quizzes generated for module: " + module.getTitle());
                            module.setQuizzes(new ArrayList<>());
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        System.err.println("Quiz generation interrupted for module: " + e.getMessage());
                        module.setQuizzes(new ArrayList<>());
                    } catch (Exception e) {
                        System.err.println("Failed to auto-generate quizzes for module: " + e.getMessage());
                        module.setQuizzes(new ArrayList<>());
                    }
                }
            }
            
            course.setModules(modules);
        }
        
        Course savedCourse = courseRepository.save(course);
        userService.addCreatedCourse(course.getCreatorId(), savedCourse.getId());
        
        System.out.println("=== COURSE SAVED TO DATABASE ===");
        System.out.println("Course ID: " + savedCourse.getId());
        System.out.println("Course Title: " + savedCourse.getTitle());
        System.out.println("Visibility: " + savedCourse.getVisibility());
        System.out.println("Target College IDs: " + savedCourse.getTargetCollegeIds());
        System.out.println("Target Audience: " + savedCourse.getTargetAudience());
        System.out.println("Creator ID: " + savedCourse.getCreatorId());
        System.out.println("Is Published: " + savedCourse.isPublished());
        System.out.println("================================");
        
        return savedCourse;
    }
    
    public Course getCourseById(String id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }
    
    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }
    
    public List<Course> getPublishedCourses() {
        return courseRepository.findByIsPublished(true);
    }
    
    public List<Course> getCoursesByCreator(String creatorId) {
        return courseRepository.findByCreatorId(creatorId);
    }
    
    public List<Course> searchCourses(String query) {
        return courseRepository.findByTitleContainingIgnoreCase(query);
    }

    public List<Course> searchCoursesForUser(String query, String userId) {
        User user = userService.getUserById(userId);
        List<Course> allCourses = courseRepository.findByTitleContainingIgnoreCaseAndIsPublished(query, true);
        
        if (user.getRole() == Role.ADMIN) {
            return allCourses;
        }
        
        return allCourses.stream()
                .filter(course -> isCourseVisibleToUser(course, user))
                .collect(Collectors.toList());
    }

    public List<Course> getAvailableCoursesForUser(String userId) {
        User user = userService.getUserById(userId);
        
        System.out.println("=== GET AVAILABLE COURSES FOR USER ===");
        System.out.println("User ID: " + userId);
        System.out.println("User Email: " + user.getEmail());
        System.out.println("User Role: " + user.getRole());
        System.out.println("User College ID: " + user.getCollegeId());
        System.out.println("User College Display Name: " + user.getCollegeDisplayName());
        System.out.println("User Affiliation Type: " + user.getAffiliationType());
        System.out.println("User Teacher Type: " + user.getTeacherType());
        
        if (user.getRole() == Role.ADMIN) {
            List<Course> allCourses = courseRepository.findByIsPublished(true);
            System.out.println("Admin user - returning all " + allCourses.size() + " published courses");
            System.out.println("=====================================");
            return allCourses;
        }
        
        List<Course> allPublishedCourses = courseRepository.findByIsPublished(true);
        System.out.println("Total published courses in database: " + allPublishedCourses.size());
        System.out.println("=====================================\n");
        
        List<Course> visibleCourses = allPublishedCourses.stream()
                .filter(course -> isCourseVisibleToUser(course, user))
                .collect(Collectors.toList());
        
        System.out.println("\n=== FINAL RESULTS ===");
        System.out.println("Courses visible to user: " + visibleCourses.size());
        System.out.println("Course titles: " + visibleCourses.stream().map(Course::getTitle).collect(Collectors.toList()));
        System.out.println("=====================================\n");
        
        return visibleCourses;
    }
    
    public Course updateCourse(String id, Course courseDetails) {
        Course course = getCourseById(id);
        
        if (courseDetails.getTitle() != null) {
            course.setTitle(courseDetails.getTitle());
        }
        if (courseDetails.getDescription() != null) {
            course.setDescription(courseDetails.getDescription());
        }
        if (courseDetails.getThumbnailUrl() != null) {
            course.setThumbnailUrl(courseDetails.getThumbnailUrl());
        }
        if (courseDetails.getBannerImageUrl() != null) {
            course.setBannerImageUrl(courseDetails.getBannerImageUrl());
        }
        if (courseDetails.getCategory() != null) {
            course.setCategory(courseDetails.getCategory());
        }
        if (courseDetails.getTags() != null) {
            course.setTags(courseDetails.getTags());
        }
        if (courseDetails.getCourseType() != null) {
            course.setCourseType(courseDetails.getCourseType());
        }
        if (courseDetails.getYoutubePlaylistId() != null) {
            course.setYoutubePlaylistId(courseDetails.getYoutubePlaylistId());
        }
        if (courseDetails.getVideoGoogleDriveFolderId() != null) {
            course.setVideoGoogleDriveFolderId(courseDetails.getVideoGoogleDriveFolderId());
        }
        if (courseDetails.getDocumentGoogleDriveFolderId() != null) {
            course.setDocumentGoogleDriveFolderId(courseDetails.getDocumentGoogleDriveFolderId());
        }
        if (courseDetails.getCertificateTemplateUrl() != null) {
            course.setCertificateTemplateUrl(courseDetails.getCertificateTemplateUrl());
        }
        if (courseDetails.getSuggestedCertifications() != null) {
            course.setSuggestedCertifications(courseDetails.getSuggestedCertifications());
        }
        if (courseDetails.getVisibility() != null) {
            course.setVisibility(courseDetails.getVisibility());
        }
        if (courseDetails.getTargetAudience() != null) {
            course.setTargetAudience(courseDetails.getTargetAudience());
        }
        if (courseDetails.getTargetCollegeIds() != null) {
            course.setTargetCollegeIds(courseDetails.getTargetCollegeIds());
        }
        
        // Handle isPublished field explicitly
        course.setPublished(courseDetails.isPublished());
        
        course.setUpdatedAt(LocalDateTime.now());
        Course savedCourse = courseRepository.save(course);
        
        // Notify enrolled students about course update
        notifyStudentsAboutCourseUpdate(savedCourse, "COURSE_UPDATED");
        
        return savedCourse;
    }
    
    public void deleteCourse(String id) {
        courseRepository.deleteById(id);
    }
    
    public Course publishCourse(String id) {
        Course course = getCourseById(id);
        course.setPublished(true);
        course.setUpdatedAt(LocalDateTime.now());
        return courseRepository.save(course);
    }
    
    public Course addModule(String courseId, Module module) {
        Course course = getCourseById(courseId);
        module.setId(UUID.randomUUID().toString());
        module.setOrderIndex(course.getModules().size() + 1);
        
        // Auto-generate quiz questions if module is a video and doesn't have quizzes
        if (module.getType() == Module.ModuleType.VIDEO && 
            (module.getQuizzes() == null || module.getQuizzes().isEmpty())) {
            try {
                List<Module.Quiz> generatedQuizzes = groqService.generateQuizQuestions(
                    module.getTitle(), 
                    module.getDescription()
                );
                module.setQuizzes(generatedQuizzes);
                System.out.println("Auto-generated " + generatedQuizzes.size() + " quiz questions for module: " + module.getTitle());
            } catch (Exception e) {
                System.err.println("Failed to auto-generate quizzes for module: " + e.getMessage());
                // Continue without quizzes if generation fails
                module.setQuizzes(new ArrayList<>());
            }
        }
        
        // Fetch video duration if it's a YouTube video
        if (module.getType() == Module.ModuleType.VIDEO && module.getYoutubeVideoId() != null) {
            try {
                int duration = youtubeService.getVideoDuration(module.getYoutubeVideoId());
                module.setDurationMinutes(duration);
            } catch (Exception e) {
                System.err.println("Failed to fetch video duration: " + e.getMessage());
            }
        }
        
        course.getModules().add(module);
        course.setUpdatedAt(LocalDateTime.now());
        Course savedCourse = courseRepository.save(course);
        
        // Notify enrolled students about new module
        notifyStudentsAboutCourseUpdate(savedCourse, "NEW_MODULE", module.getTitle());
        
        return savedCourse;
    }
    
    public Course updateModule(String courseId, String moduleId, Module moduleDetails) {
        Course course = getCourseById(courseId);
        
        for (int i = 0; i < course.getModules().size(); i++) {
            Module module = course.getModules().get(i);
            if (module.getId().equals(moduleId)) {
                if (moduleDetails.getTitle() != null) module.setTitle(moduleDetails.getTitle());
                if (moduleDetails.getDescription() != null) module.setDescription(moduleDetails.getDescription());
                if (moduleDetails.getVideoUrl() != null) module.setVideoUrl(moduleDetails.getVideoUrl());
                if (moduleDetails.getDocumentUrl() != null) module.setDocumentUrl(moduleDetails.getDocumentUrl());
                if (moduleDetails.getQuizzes() != null) module.setQuizzes(moduleDetails.getQuizzes());
                
                course.getModules().set(i, module);
                break;
            }
        }
        
        course.setUpdatedAt(LocalDateTime.now());
        return courseRepository.save(course);
    }
    
    public void deleteModule(String courseId, String moduleId) {
        Course course = getCourseById(courseId);
        course.getModules().removeIf(m -> m.getId().equals(moduleId));
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);
    }
    
    /**
     * Refresh video durations and generate quizzes for existing course modules
     */
    public Course refreshCourseData(String courseId) {
        Course course = getCourseById(courseId);
        
        for (Module module : course.getModules()) {
            // Refresh video duration if it's a YouTube video
            if (module.getType() == Module.ModuleType.VIDEO && module.getYoutubeVideoId() != null) {
                try {
                    int duration = youtubeService.getVideoDuration(module.getYoutubeVideoId());
                    module.setDurationMinutes(duration);
                    System.out.println("Updated duration for module: " + module.getTitle() + " to " + duration + " mins");
                } catch (Exception e) {
                    System.err.println("Failed to fetch video duration for module: " + module.getTitle());
                }
            }
            
            // Auto-generate quizzes if missing
            if (module.getType() == Module.ModuleType.VIDEO && 
                (module.getQuizzes() == null || module.getQuizzes().isEmpty())) {
                try {
                    List<Module.Quiz> generatedQuizzes = groqService.generateQuizQuestions(
                        module.getTitle(), 
                        module.getDescription()
                    );
                    module.setQuizzes(generatedQuizzes);
                    System.out.println("Generated " + generatedQuizzes.size() + " quiz questions for module: " + module.getTitle());
                } catch (Exception e) {
                    System.err.println("Failed to generate quizzes for module: " + module.getTitle());
                }
            }
        }
        
        course.setUpdatedAt(LocalDateTime.now());
        return courseRepository.save(course);
    }
    
    public void incrementEnrollment(String courseId) {
        Course course = getCourseById(courseId);
        course.setEnrolledCount(course.getEnrolledCount() + 1);
        courseRepository.save(course);
    }
    
    public void decrementEnrollment(String courseId) {
        Course course = getCourseById(courseId);
        if (course.getEnrolledCount() > 0) {
            course.setEnrolledCount(course.getEnrolledCount() - 1);
            courseRepository.save(course);
        }
    }

    private String normalizePlaylistId(String rawValue) {
        if (rawValue == null) {
            return null;
        }
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.contains("list=")) {
            Pattern pattern = Pattern.compile("[?&]list=([^&]+)");
            Matcher matcher = pattern.matcher(trimmed);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return trimmed;
    }

    private void enforceCreatorRules(Course course) {
        User creator = userService.getUserById(course.getCreatorId());
        course.setCreatorName(creator.getFullName());
        course.setCreatedByTeacherType(creator.getTeacherType());

        if (course.getVisibility() == null) {
            course.setVisibility(CourseVisibility.GLOBAL);
        }
        if (course.getTargetAudience() == null) {
            course.setTargetAudience(TargetAudience.BOTH);
        }
        if (course.getTargetCollegeIds() == null) {
            course.setTargetCollegeIds(new ArrayList<>());
        }

        if (course.getVisibility() == CourseVisibility.COLLEGE_ONLY) {
            if (creator.getRole() == Role.ADMIN) {
                if (course.getTargetCollegeIds().isEmpty()) {
                    throw new RuntimeException("Admin must specify target colleges for college-only courses");
                }
                return;
            }
            if (creator.getRole() != Role.TEACHER || creator.getTeacherType() != TeacherType.COLLEGE_FACULTY) {
                throw new RuntimeException("Only verified college teachers can create college-only courses");
            }
            
            // Check if teacher has valid college access (either admin-assigned OR approved membership)
            boolean hasAdminAssignedCollege = creator.getCollegeId() != null && creator.getCollegeDisplayName() != null;
            boolean hasApprovedMembership = creator.getCollegeMembershipId() != null && 
                                           collegeMembershipService.isMembershipApproved(creator.getCollegeMembershipId());
            
            if (!hasAdminAssignedCollege && !hasApprovedMembership) {
                System.err.println("❌ Teacher " + creator.getId() + " has no valid college access");
                System.err.println("   collegeId: " + creator.getCollegeId());
                System.err.println("   collegeDisplayName: " + creator.getCollegeDisplayName());
                System.err.println("   collegeMembershipId: " + creator.getCollegeMembershipId());
                throw new RuntimeException("Teacher must have an approved college membership or admin-assigned college");
            }
            
            if (course.getTargetCollegeIds().isEmpty()) {
                course.setTargetCollegeIds(new ArrayList<>(List.of(creator.getCollegeId())));
                System.out.println("✅ Auto-assigned course to teacher's college: " + creator.getCollegeId());
            } else if (!course.getTargetCollegeIds().contains(creator.getCollegeId())) {
                throw new RuntimeException("College-only courses can only target the creator's college");
            }
        } else {
            course.setTargetCollegeIds(new ArrayList<>());
        }
    }

    private boolean isCourseVisibleToUser(Course course, User user) {
        System.out.println("\n--- Checking visibility for course: " + course.getTitle() + " ---");
        System.out.println("Course visibility: " + course.getVisibility());
        System.out.println("Course targetCollegeIds: " + course.getTargetCollegeIds());
        System.out.println("Course targetAudience: " + course.getTargetAudience());
        System.out.println("User ID: " + user.getId());
        System.out.println("User Role: " + user.getRole());
        System.out.println("User College ID: " + user.getCollegeId());
        System.out.println("User College Display Name: " + user.getCollegeDisplayName());
        
        // Check if course matches target audience (STUDENTS, TEACHERS, or BOTH)
        if (!matchesAudience(course, user)) {
            System.out.println("❌ Does not match target audience");
            return false;
        }
        
        // Admin can see everything
        if (user.getRole() == Role.ADMIN) {
            System.out.println("✅ Admin can see all courses");
            return true;
        }
        
        // GLOBAL courses are visible to everyone
        if (course.getVisibility() == CourseVisibility.GLOBAL) {
            System.out.println("✅ Global course - visible to everyone");
            return true;
        }
        
        // COLLEGE_ONLY courses require approved college membership OR admin-assigned college
        if (course.getVisibility() == CourseVisibility.COLLEGE_ONLY) {
            // User must have a college affiliation
            if (user.getCollegeId() == null) {
                System.out.println("❌ User has no collegeId - cannot see college course");
                return false; // No college = cannot see college-only courses
            }
            
            // Course must target the user's college
            if (course.getTargetCollegeIds() == null || course.getTargetCollegeIds().isEmpty()) {
                System.out.println("❌ Course has no target colleges");
                return false;
            }
            
            // LEGACY SUPPORT: Check BOTH college ID (new) AND college name (old)
            // Old courses stored college names like "K. Ramakrishnan College of Engineering"
            // New courses store college IDs like "3801"
            boolean targetsUserCollege = course.getTargetCollegeIds().contains(user.getCollegeId()) ||
                                          course.getTargetCollegeIds().contains(user.getCollegeDisplayName());
            
            System.out.println("Does course target user's college? " + targetsUserCollege);
            System.out.println("Course targets: " + course.getTargetCollegeIds());
            System.out.println("User college ID: " + user.getCollegeId());
            System.out.println("User college Name: " + user.getCollegeDisplayName());
            
            if (!targetsUserCollege) {
                System.out.println("❌ Course is for other colleges");
                return false; // Course is for other colleges
            }
            
            // Accept EITHER:
            // 1. Admin-assigned college (user.collegeDisplayName is set) - most direct way
            // 2. Approved membership record
            boolean isAdminAssigned = user.getCollegeDisplayName() != null && !user.getCollegeDisplayName().isEmpty();
            boolean hasApprovedMembership = collegeMembershipService.hasApprovedMembership(user.getId(), user.getCollegeId());
            
            System.out.println("isAdminAssigned: " + isAdminAssigned + " (collegeDisplayName: " + user.getCollegeDisplayName() + ")");
            System.out.println("hasApprovedMembership: " + hasApprovedMembership);
            
            if (!isAdminAssigned && !hasApprovedMembership) {
                System.out.println("❌ User has no valid access to college " + user.getCollegeId());
                return false; // No valid college access = cannot see courses
            }
            
            System.out.println("✅ User can see this college course!");
            return true; // User has valid college access and course targets their college
        }
        
        System.out.println("❌ Unknown visibility type or condition");
        return false;
    }

    private boolean matchesAudience(Course course, User user) {
        TargetAudience audience = course.getTargetAudience() != null ? course.getTargetAudience() : TargetAudience.BOTH;
        return switch (audience) {
            case STUDENTS -> user.getRole() == Role.STUDENT;
            case TEACHERS -> user.getRole() == Role.TEACHER || user.getRole() == Role.ADMIN;
            case BOTH -> true;
        };
    }
    
    // ==================== QUIZ MANAGEMENT METHODS ====================
    
    /**
     * Add a new quiz to a specific module
     */
    public Module.Quiz addQuizToModule(String courseId, String moduleId, QuizRequest quizRequest) {
        Course course = getCourseById(courseId);
        
        Module module = course.getModules().stream()
            .filter(m -> m.getId().equals(moduleId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Module not found"));
        
        // Create new quiz with unique ID
        Module.Quiz quiz = new Module.Quiz();
        quiz.setId(UUID.randomUUID().toString());
        quiz.setQuestion(quizRequest.getQuestion());
        quiz.setOptions(quizRequest.getOptions());
        quiz.setCorrectAnswerIndex(quizRequest.getCorrectAnswerIndex());
        quiz.setPoints(quizRequest.getPoints());
        
        // Add quiz to module
        if (module.getQuizzes() == null) {
            module.setQuizzes(new ArrayList<>());
        }
        module.getQuizzes().add(quiz);
        
        // Update course
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);
        
        return quiz;
    }
    
    /**
     * Update an existing quiz in a module
     */
    public Module.Quiz updateQuiz(String courseId, String moduleId, String quizId, QuizRequest quizRequest) {
        Course course = getCourseById(courseId);
        
        Module module = course.getModules().stream()
            .filter(m -> m.getId().equals(moduleId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Module not found"));
        
        Module.Quiz quiz = module.getQuizzes().stream()
            .filter(q -> q.getId().equals(quizId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Quiz not found"));
        
        // Update quiz fields
        quiz.setQuestion(quizRequest.getQuestion());
        quiz.setOptions(quizRequest.getOptions());
        quiz.setCorrectAnswerIndex(quizRequest.getCorrectAnswerIndex());
        quiz.setPoints(quizRequest.getPoints());
        
        // Update course
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);
        
        return quiz;
    }
    
    /**
     * Delete a quiz from a module
     */
    public void deleteQuiz(String courseId, String moduleId, String quizId) {
        Course course = getCourseById(courseId);
        
        Module module = course.getModules().stream()
            .filter(m -> m.getId().equals(moduleId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Module not found"));
        
        boolean removed = module.getQuizzes().removeIf(q -> q.getId().equals(quizId));
        
        if (!removed) {
            throw new RuntimeException("Quiz not found");
        }
        
        // Update course
        course.setUpdatedAt(LocalDateTime.now());
        courseRepository.save(course);
    }
    
    /**
     * Get all quizzes for a specific module
     */
    public List<Module.Quiz> getModuleQuizzes(String courseId, String moduleId) {
        Course course = getCourseById(courseId);
        
        Module module = course.getModules().stream()
            .filter(m -> m.getId().equals(moduleId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Module not found"));
        
        return module.getQuizzes() != null ? module.getQuizzes() : new ArrayList<>();
    }
    
    /**
     * Auto-generate quizzes for a module using AI
     */
    public List<Module.Quiz> generateQuizzesForModule(String courseId, String moduleId) {
        Course course = getCourseById(courseId);
        
        Module module = course.getModules().stream()
            .filter(m -> m.getId().equals(moduleId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Module not found"));
        
        try {
            // Generate quizzes using AI
            List<Module.Quiz> generatedQuizzes = groqService.generateQuizQuestions(
                module.getTitle(), 
                module.getDescription()
            );
            
            if (generatedQuizzes != null && !generatedQuizzes.isEmpty()) {
                // Add generated quizzes to module
                if (module.getQuizzes() == null) {
                    module.setQuizzes(new ArrayList<>());
                }
                module.getQuizzes().addAll(generatedQuizzes);
                
                // Update course
                course.setUpdatedAt(LocalDateTime.now());
                courseRepository.save(course);
                
                return generatedQuizzes;
            } else {
                throw new RuntimeException("Failed to generate quizzes. Please try again or add them manually.");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate quizzes: " + e.getMessage());
        }
    }
    
    /**
     * Notify all enrolled students about course updates
     */
    private void notifyStudentsAboutCourseUpdate(Course course, String eventType) {
        notifyStudentsAboutCourseUpdate(course, eventType, null);
    }
    
    /**
     * Notify all enrolled students about course updates with additional detail
     */
    private void notifyStudentsAboutCourseUpdate(Course course, String eventType, String additionalInfo) {
        try {
            // Get all enrolled students
            List<Enrollment> enrollments = enrollmentRepository.findByCourseId(course.getId());
            
            String title;
            String message;
            
            switch (eventType) {
                case "COURSE_UPDATED":
                    title = "📚 Course Updated: " + course.getTitle();
                    message = "The course '" + course.getTitle() + "' has been updated. Check out the new content!";
                    break;
                case "NEW_MODULE":
                    title = "🆕 New Content: " + course.getTitle();
                    message = "A new module '" + (additionalInfo != null ? additionalInfo : "New Module") + 
                              "' has been added to the course '" + course.getTitle() + "'. Start learning now!";
                    break;
                default:
                    title = "Course Update: " + course.getTitle();
                    message = "There's an update to the course '" + course.getTitle() + "'.";
            }
            
            int notifiedCount = 0;
            for (Enrollment enrollment : enrollments) {
                if (enrollment.getStatus() == Enrollment.EnrollmentStatus.ACTIVE) {
                    notificationService.createNotification(
                        enrollment.getUserId(),
                        Notification.NotificationType.COURSE_UPDATE,
                        title,
                        message,
                        course.getId(),
                        "COURSE"
                    );
                    notifiedCount++;
                }
            }
            
            System.out.println("Course notification (" + eventType + ") sent to " + notifiedCount + " enrolled students");
            
        } catch (Exception e) {
            System.err.println("Failed to send course update notifications: " + e.getMessage());
        }
    }
}
