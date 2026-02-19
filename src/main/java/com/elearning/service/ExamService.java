package com.elearning.service;

import com.elearning.model.Enrollment;
import com.elearning.model.Exam;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.model.Course;
import com.elearning.repository.ExamRepository;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExamService {
    
    @Autowired
    private ExamRepository examRepository;
    
    @Autowired
    private EnrollmentRepository enrollmentRepository;
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private CourseService courseService;
    
    @Autowired
    private UserRepository userRepository;
    
    public Exam createExam(Exam exam) {
        exam.setCreatedAt(LocalDateTime.now());
        exam.setUpdatedAt(LocalDateTime.now());
        
        // Calculate total marks from questions
        int totalMarks = exam.getQuestions().stream()
                .mapToInt(Exam.Question::getPoints)
                .sum();
        exam.setTotalMarks(totalMarks);
        
        // Populate course name if courseId is provided
        if (exam.getCourseId() != null && !exam.getCourseId().isEmpty()) {
            try {
                Course course = courseService.getCourseById(exam.getCourseId());
                exam.setCourseName(course.getTitle());
            } catch (Exception e) {
                System.out.println("Could not find course: " + exam.getCourseId());
            }
        }
        
        Exam saved = examRepository.save(exam);
        
        // If exam is scheduled, notify enrolled students
        if (exam.getScheduledAt() != null && exam.getCourseId() != null) {
            notifyStudentsAboutExam(saved);
        }
        
        return saved;
    }
    
    public Exam getExamById(String id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exam not found"));
        
        // Populate courseName if missing (for backward compatibility)
        if (exam.getCourseId() != null && !exam.getCourseId().isEmpty() &&
            (exam.getCourseName() == null || exam.getCourseName().isEmpty())) {
            try {
                Course course = courseService.getCourseById(exam.getCourseId());
                exam.setCourseName(course.getTitle());
                // Save the updated exam with courseName
                examRepository.save(exam);
            } catch (Exception e) {
                System.out.println("Could not find course for exam: " + exam.getCourseId());
            }
        }
        
        return exam;
    }
    
    /**
     * Get exam for student - filters hidden test case details from coding questions
     * Hidden test cases will have input/expectedOutput set to null but isHidden=true preserved
     */
    public Exam getExamForStudent(String id) {
        Exam exam = getExamById(id);
        
        // Filter hidden test case details from all coding questions
        if (exam.getQuestions() != null) {
            for (Exam.Question question : exam.getQuestions()) {
                if (question.getTestCases() != null) {
                    List<Exam.TestCase> filteredTestCases = new ArrayList<>();
                    for (Exam.TestCase tc : question.getTestCases()) {
                        if (tc.isHidden()) {
                            // For hidden test cases, only keep that it exists and is hidden
                            Exam.TestCase hiddenTc = new Exam.TestCase();
                            hiddenTc.setHidden(true);
                            // Don't include input/expectedOutput
                            filteredTestCases.add(hiddenTc);
                        } else {
                            // Non-hidden test cases are returned as-is
                            filteredTestCases.add(tc);
                        }
                    }
                    question.setTestCases(filteredTestCases);
                }
            }
        }
        
        return exam;
    }
    
    public List<Exam> getAllExams() {
        List<Exam> exams = examRepository.findAll();
        // Populate courseName for exams that don't have it
        exams.forEach(this::populateCourseName);
        return exams;
    }
    
    /**
     * Helper method to populate courseName if missing
     */
    private void populateCourseName(Exam exam) {
        if (exam.getCourseId() != null && !exam.getCourseId().isEmpty() &&
            (exam.getCourseName() == null || exam.getCourseName().isEmpty())) {
            try {
                Course course = courseService.getCourseById(exam.getCourseId());
                exam.setCourseName(course.getTitle());
                examRepository.save(exam);
            } catch (Exception e) {
                // Silently ignore - course might have been deleted
            }
        }
    }
    
    public List<Exam> getExamsByCourse(String courseId) {
        return examRepository.findByCourseId(courseId);
    }
    
    public List<Exam> getExamsByCreator(String creatorId) {
        return examRepository.findByCreatorId(creatorId);
    }
    
    /**
     * Get exams for a specific student, filtered by:
     * 1. Student's enrolled courses
     * 2. Published status
     * Note: College targeting is handled at enrollment level, not exam level
     */
    public List<Exam> getExamsForStudent(String studentId) {
        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new RuntimeException("Student not found"));
        
        System.out.println("=== GET EXAMS FOR STUDENT ===");
        System.out.println("Student ID: " + studentId);
        System.out.println("Student Email: " + student.getEmail());
        System.out.println("Enrolled Courses: " + student.getEnrolledCourses());
        
        // Get all exams from student's enrolled courses
        List<String> enrolledCourses = student.getEnrolledCourses();
        if (enrolledCourses == null || enrolledCourses.isEmpty()) {
            System.out.println("No enrolled courses - returning empty list");
            return List.of();
        }
        
        // Get all exams from enrolled courses and filter by published status
        List<Exam> allExams = enrolledCourses.stream()
            .flatMap(courseId -> {
                List<Exam> courseExams = examRepository.findByCourseId(courseId);
                System.out.println("Course " + courseId + " has " + courseExams.size() + " exams");
                return courseExams.stream();
            })
            .filter(exam -> {
                boolean isPublished = exam.isPublished();
                System.out.println("Exam: " + exam.getTitle() + " (ID: " + exam.getId() + ") - Published: " + isPublished);
                return isPublished;
            })
            .collect(Collectors.toList());
        
        System.out.println("Total published exams for student: " + allExams.size());
        System.out.println("============================");
        
        // Populate courseName for exams that don't have it
        allExams.forEach(this::populateCourseName);
        
        return allExams;
    }
    
    public Exam updateExam(String id, Exam examDetails) {
        Exam exam = getExamById(id);
        
        if (examDetails.getTitle() != null) {
            exam.setTitle(examDetails.getTitle());
        }
        if (examDetails.getDescription() != null) {
            exam.setDescription(examDetails.getDescription());
        }
        if (examDetails.getFee() > 0) {
            exam.setFee(examDetails.getFee());
        }
        if (examDetails.getDurationMinutes() > 0) {
            exam.setDurationMinutes(examDetails.getDurationMinutes());
        }
        if (examDetails.getScheduledAt() != null) {
            exam.setScheduledAt(examDetails.getScheduledAt());
            // Auto-publish when scheduling date is set
            exam.setPublished(true);
        }
        if (examDetails.getScheduledEndTime() != null) {
            exam.setScheduledEndTime(examDetails.getScheduledEndTime());
        }
        if (examDetails.getExamLink() != null) {
            exam.setExamLink(examDetails.getExamLink());
        }
        if (examDetails.getMeetLink() != null) {
            exam.setMeetLink(examDetails.getMeetLink());
        }
        if (examDetails.getQuestions() != null) {
            exam.setQuestions(examDetails.getQuestions());
            
            // Recalculate total marks
            int totalMarks = exam.getQuestions().stream()
                    .mapToInt(Exam.Question::getPoints)
                    .sum();
            exam.setTotalMarks(totalMarks);
        }
        if (examDetails.getCouponCode() != null) {
            exam.setCouponCode(examDetails.getCouponCode());
        }
        if (examDetails.getType() != null) {
            exam.setType(examDetails.getType());
        }
        
        exam.setUpdatedAt(LocalDateTime.now());
        
        // Update course name if courseId changed or courseName is missing
        if (exam.getCourseId() != null && !exam.getCourseId().isEmpty() && 
            (exam.getCourseName() == null || exam.getCourseName().isEmpty())) {
            try {
                Course course = courseService.getCourseById(exam.getCourseId());
                exam.setCourseName(course.getTitle());
            } catch (Exception e) {
                System.out.println("Could not find course: " + exam.getCourseId());
            }
        }
        
        Exam savedExam = examRepository.save(exam);
        
        // If exam is now scheduled and published, notify students
        if (savedExam.getScheduledAt() != null && savedExam.isPublished() && savedExam.getCourseId() != null) {
            notifyStudentsAboutExam(savedExam);
        }
        
        return savedExam;
    }
    
    public void deleteExam(String id) {
        examRepository.deleteById(id);
    }
    
    public Exam publishExam(String id) {
        Exam exam = getExamById(id);
        exam.setPublished(true);
        return examRepository.save(exam);
    }
    
    /**
     * Schedule an exam and notify all enrolled students
     */
    public Exam scheduleExam(String examId, LocalDateTime scheduledAt, String schedulerId) {
        Exam exam = getExamById(examId);
        
        // Verify scheduler permissions
        if (!canScheduleExam(schedulerId, exam.getCourseId())) {
            throw new RuntimeException("You don't have permission to schedule this exam");
        }
        
        // Set scheduled date and publish exam
        exam.setScheduledAt(scheduledAt);
        exam.setPublished(true); // Auto-publish when scheduling
        exam.setUpdatedAt(LocalDateTime.now());
        exam = examRepository.save(exam);
        
        // Notify enrolled students
        notifyStudentsAboutExam(exam);
        
        return exam;
    }
    
    /**
     * Notify all enrolled students about a scheduled exam
     */
    private void notifyStudentsAboutExam(Exam exam) {
        if (exam.getCourseId() == null || exam.getScheduledAt() == null) {
            return;
        }
        
        // Get course details for notification
        String courseTitle = courseService.getCourseById(exam.getCourseId()).getTitle();
        
        // Notify all enrolled students
        List<Enrollment> enrollments = enrollmentRepository.findByCourseId(exam.getCourseId());
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");
        String formattedDate = exam.getScheduledAt().format(formatter);
        
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStatus() == Enrollment.EnrollmentStatus.ACTIVE) {
                notificationService.createNotification(
                    enrollment.getUserId(),
                    Notification.NotificationType.EXAM_SCHEDULED,
                    "Exam Scheduled: " + exam.getTitle(),
                    "An exam has been scheduled for the course '" + courseTitle + "'. " +
                    "Exam: " + exam.getTitle() + " on " + formattedDate + ". " +
                    (exam.getDurationMinutes() > 0 ? "Duration: " + exam.getDurationMinutes() + " minutes. " : "") +
                    "Please prepare accordingly.",
                    exam.getId(),
                    "EXAM"
                );
            }
        }
        
        System.out.println("Exam scheduled and " + enrollments.size() + " students notified");
    }
    
    /**
     * Check if user can schedule exam (ADMIN can schedule all, TEACHER can schedule own courses)
     */
    private boolean canScheduleExam(String userId, String courseId) {
        try {
            var course = courseService.getCourseById(courseId);
            
            // Admin can schedule any exam
            // Teachers can only schedule exams for their own courses
            return course.getCreatorId().equals(userId);
        } catch (Exception e) {
            return false;
        }
    }
}
