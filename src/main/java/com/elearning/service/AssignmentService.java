package com.elearning.service;

import com.elearning.model.Assignment;
import com.elearning.model.Course;
import com.elearning.model.Enrollment;
import com.elearning.model.Notification;
import com.elearning.model.Submission;
import com.elearning.model.User;
import com.elearning.repository.AssignmentRepository;
import com.elearning.repository.EnrollmentRepository;
import com.elearning.repository.SubmissionRepository;
import com.elearning.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssignmentService {
    
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final AutoGradingService autoGradingService;
    private final NotificationService notificationService;
    private final EnrollmentRepository enrollmentRepository;
    
    @Autowired
    @Lazy
    private CourseService courseService;
    
    public Assignment createAssignment(Assignment assignment) {
        assignment.setCreatedAt(LocalDateTime.now());
        Assignment savedAssignment = assignmentRepository.save(assignment);
        
        // Notify all enrolled students about the new assignment
        notifyStudentsAboutAssignment(savedAssignment, "NEW_ASSIGNMENT");
        
        return savedAssignment;
    }
    
    public Assignment updateAssignment(String assignmentId, Assignment updatedAssignment) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new RuntimeException("Assignment not found"));
        
        assignment.setTitle(updatedAssignment.getTitle());
        assignment.setDescription(updatedAssignment.getDescription());
        assignment.setDueDate(updatedAssignment.getDueDate());
        assignment.setMaxScore(updatedAssignment.getMaxScore());
        assignment.setType(updatedAssignment.getType());
        assignment.setAllowLateSubmission(updatedAssignment.isAllowLateSubmission());
        assignment.setEnablePeerReview(updatedAssignment.isEnablePeerReview());
        assignment.setPeerReviewCount(updatedAssignment.getPeerReviewCount());
        assignment.setInstructions(updatedAssignment.getInstructions());
        assignment.setQuizQuestions(updatedAssignment.getQuizQuestions());
        assignment.setTestCases(updatedAssignment.getTestCases());
        assignment.setAllowedLanguages(updatedAssignment.getAllowedLanguages());
        assignment.setTimeLimit(updatedAssignment.getTimeLimit());
        assignment.setStarterCode(updatedAssignment.getStarterCode());
        
        Assignment savedAssignment = assignmentRepository.save(assignment);
        
        // Notify all enrolled students about assignment update
        notifyStudentsAboutAssignment(savedAssignment, "ASSIGNMENT_UPDATED");
        
        return savedAssignment;
    }
    
    public void deleteAssignment(String assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new RuntimeException("Assignment not found"));
        
        // Notify enrolled students about deleted assignment before deleting
        notifyStudentsAboutAssignment(assignment, "ASSIGNMENT_DELETED");
        
        // Also delete all submissions for this assignment
        List<Submission> submissions = submissionRepository.findByAssignmentId(assignmentId);
        submissionRepository.deleteAll(submissions);
        assignmentRepository.deleteById(assignmentId);
    }
    
    public Assignment getAssignment(String assignmentId) {
        return assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new RuntimeException("Assignment not found"));
    }
    
    /**
     * Get assignment for student - filters hidden test case details
     * Hidden test cases will have input/expectedOutput set to null but isHidden=true preserved
     */
    public Assignment getAssignmentForStudent(String assignmentId) {
        Assignment assignment = getAssignment(assignmentId);
        
        // Filter hidden test case details - keep the test case count but hide input/output
        if (assignment.getTestCases() != null) {
            List<Assignment.TestCase> filteredTestCases = new ArrayList<>();
            for (Assignment.TestCase tc : assignment.getTestCases()) {
                if (tc.isHidden()) {
                    // For hidden test cases, only keep that it exists and is hidden
                    Assignment.TestCase hiddenTc = new Assignment.TestCase();
                    hiddenTc.setHidden(true);
                    hiddenTc.setPoints(tc.getPoints());
                    hiddenTc.setDescription("Hidden test case");
                    // Don't include input/expectedOutput
                    filteredTestCases.add(hiddenTc);
                } else {
                    // Non-hidden test cases are returned as-is
                    filteredTestCases.add(tc);
                }
            }
            assignment.setTestCases(filteredTestCases);
        }
        
        return assignment;
    }
    
    public List<Assignment> getCourseAssignments(String courseId) {
        return assignmentRepository.findByCourseId(courseId);
    }
    
    public List<Assignment> getModuleAssignments(String courseId, String moduleId) {
        return assignmentRepository.findByCourseIdAndModuleId(courseId, moduleId);
    }
    
    public List<Assignment> getTeacherAssignments(String teacherId) {
        return assignmentRepository.findByCreatedBy(teacherId);
    }
    
    // Submission methods
    public Submission submitAssignment(Submission submission) {
        Assignment assignment = getAssignment(submission.getAssignmentId());
        
        // Check if already submitted
        submissionRepository.findByAssignmentIdAndStudentId(
            submission.getAssignmentId(), 
            submission.getStudentId()
        ).ifPresent(existing -> {
            throw new RuntimeException("You have already submitted this assignment");
        });
        
        // Populate student name
        User student = userRepository.findByEmail(submission.getStudentId())
            .orElseThrow(() -> new RuntimeException("Student not found"));
        submission.setStudentName(student.getFullName());
        
        submission.setSubmittedAt(LocalDateTime.now());
        
        // Check if late
        if (LocalDateTime.now().isAfter(assignment.getDueDate())) {
            if (!assignment.isAllowLateSubmission()) {
                throw new RuntimeException("Late submissions are not allowed");
            }
            submission.setStatus(Submission.SubmissionStatus.LATE);
        } else {
            submission.setStatus(Submission.SubmissionStatus.SUBMITTED);
        }
        
        // Auto-grade if quiz or code assignment
        if (assignment.getType() == Assignment.AssignmentType.QUIZ) {
            autoGradingService.gradeQuizSubmission(submission, assignment);
        } else if (assignment.getType() == Assignment.AssignmentType.CODE) {
            autoGradingService.gradeCodeSubmission(submission, assignment);
        }
        
        return submissionRepository.save(submission);
    }
    
    public Submission gradeSubmission(String submissionId, double score, String feedback, String graderId) {
        Submission submission = submissionRepository.findById(submissionId)
            .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        Assignment assignment = getAssignment(submission.getAssignmentId());
        
        if (score > assignment.getMaxScore()) {
            throw new RuntimeException("Score cannot exceed maximum score");
        }
        
        submission.setScore((int) Math.round(score));
        submission.setTeacherFeedback(feedback);
        submission.setGradedBy(graderId);
        submission.setGradedAt(LocalDateTime.now());
        submission.setStatus(Submission.SubmissionStatus.GRADED);
        
        Submission savedSubmission = submissionRepository.save(submission);
        
        // Send notification to student about graded assignment
        notificationService.createNotification(
            submission.getStudentId(),
            Notification.NotificationType.ASSIGNMENT,
            "Assignment Graded! 📝",
            "Your submission for \"" + assignment.getTitle() + "\" has been graded. Score: " + submission.getScore() + "/" + assignment.getMaxScore(),
            submission.getAssignmentId(),
            "ASSIGNMENT"
        );
        
        return savedSubmission;
    }
    
    public Submission addPeerReview(String submissionId, String reviewerId, double score, String feedback) {
        Submission submission = submissionRepository.findById(submissionId)
            .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        Assignment assignment = getAssignment(submission.getAssignmentId());
        
        if (!assignment.isEnablePeerReview()) {
            throw new RuntimeException("Peer review is not enabled for this assignment");
        }
        
        // Check if reviewer already reviewed
        boolean alreadyReviewed = submission.getPeerReviews().stream()
            .anyMatch(pr -> pr.getReviewerId().equals(reviewerId));
        
        if (alreadyReviewed) {
            throw new RuntimeException("You have already reviewed this submission");
        }
        
        Submission.PeerReview peerReview = new Submission.PeerReview();
        peerReview.setReviewerId(reviewerId);
        peerReview.setScore((int) Math.round(score));
        peerReview.setFeedback(feedback);
        peerReview.setReviewedAt(LocalDateTime.now());
        
        submission.getPeerReviews().add(peerReview);
        
        return submissionRepository.save(submission);
    }
    
    public List<Submission> getAssignmentSubmissions(String assignmentId) {
        List<Submission> submissions = submissionRepository.findByAssignmentId(assignmentId);
        // Populate student names if missing
        submissions.forEach(submission -> {
            if (submission.getStudentName() == null || submission.getStudentName().isEmpty()) {
                userRepository.findByEmail(submission.getStudentId())
                    .ifPresent(user -> submission.setStudentName(user.getFullName()));
            }
        });
        return submissions;
    }
    
    public List<Submission> getStudentSubmissions(String studentId) {
        return submissionRepository.findByStudentId(studentId);
    }
    
    public Submission getStudentSubmission(String assignmentId, String studentId) {
        return submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)
            .orElse(null);
    }
    
    // Revoke submission - allows teacher/admin to delete a student's submission
    public void revokeSubmission(String submissionId, String revokedBy) {
        Submission submission = submissionRepository.findById(submissionId)
            .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        Assignment assignment = getAssignment(submission.getAssignmentId());
        
        // Send notification to student
        notificationService.createNotification(
            submission.getStudentId(),
            com.elearning.model.Notification.NotificationType.ASSIGNMENT,
            "Assignment Submission Revoked",
            "Your submission for '" + assignment.getTitle() + "' has been revoked. Please resubmit.",
            assignment.getId(),
            "ASSIGNMENT"
        );
        
        // Delete the submission
        submissionRepository.delete(submission);
    }
    
    /**
     * Notify all enrolled students about an assignment event
     * @param assignment The assignment
     * @param eventType NEW_ASSIGNMENT, ASSIGNMENT_UPDATED, or ASSIGNMENT_DELETED
     */
    private void notifyStudentsAboutAssignment(Assignment assignment, String eventType) {
        if (assignment.getCourseId() == null) {
            System.out.println("Assignment has no courseId - skipping notifications");
            return;
        }
        
        try {
            // Get course details for notification
            Course course = courseService.getCourseById(assignment.getCourseId());
            String courseTitle = course.getTitle();
            
            // Get all enrolled students
            List<Enrollment> enrollments = enrollmentRepository.findByCourseId(assignment.getCourseId());
            
            String title;
            String message;
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a");
            String dueDateStr = assignment.getDueDate() != null ? 
                assignment.getDueDate().format(formatter) : "No due date";
            
            switch (eventType) {
                case "NEW_ASSIGNMENT":
                    title = "📝 New Assignment: " + assignment.getTitle();
                    message = "A new " + assignment.getType() + " assignment '" + assignment.getTitle() + 
                              "' has been posted for course '" + courseTitle + "'. Due: " + dueDateStr;
                    break;
                case "ASSIGNMENT_UPDATED":
                    title = "✏️ Assignment Updated: " + assignment.getTitle();
                    message = "The assignment '" + assignment.getTitle() + "' in course '" + courseTitle + 
                              "' has been updated. Due: " + dueDateStr + ". Please review the changes.";
                    break;
                case "ASSIGNMENT_DELETED":
                    title = "🗑️ Assignment Removed: " + assignment.getTitle();
                    message = "The assignment '" + assignment.getTitle() + "' has been removed from course '" + 
                              courseTitle + "'.";
                    break;
                default:
                    title = "Assignment Update";
                    message = "There's an update to assignment '" + assignment.getTitle() + "' in course '" + courseTitle + "'.";
            }
            
            int notifiedCount = 0;
            for (Enrollment enrollment : enrollments) {
                if (enrollment.getStatus() == Enrollment.EnrollmentStatus.ACTIVE) {
                    notificationService.createNotification(
                        enrollment.getUserId(),
                        Notification.NotificationType.ASSIGNMENT,
                        title,
                        message,
                        assignment.getId(),
                        "ASSIGNMENT"
                    );
                    notifiedCount++;
                }
            }
            
            System.out.println("Assignment notification (" + eventType + ") sent to " + notifiedCount + " students");
            
        } catch (Exception e) {
            System.err.println("Failed to send assignment notifications: " + e.getMessage());
        }
    }
}
