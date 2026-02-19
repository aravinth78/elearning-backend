package com.elearning.service;

import com.elearning.model.Assignment;
import com.elearning.model.Submission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AutoGradingService {
    
    @Autowired
    private Judge0Service judge0Service;
    
    /**
     * Auto-grade a quiz submission
     */
    public void gradeQuizSubmission(Submission submission, Assignment assignment) {
        if (assignment.getType() != Assignment.AssignmentType.QUIZ) {
            throw new IllegalArgumentException("Assignment is not a quiz");
        }
        
        List<Assignment.QuizQuestion> questions = assignment.getQuizQuestions();
        List<Integer> studentAnswers = submission.getQuizAnswers();
        
        int totalPoints = 0;
        int earnedPoints = 0;
        
        for (int i = 0; i < questions.size(); i++) {
            Assignment.QuizQuestion question = questions.get(i);
            totalPoints += question.getPoints();
            
            if (i < studentAnswers.size()) {
                int studentAnswer = studentAnswers.get(i);
                if (studentAnswer == question.getCorrectOptionIndex()) {
                    earnedPoints += question.getPoints();
                }
            }
        }
        
        // Calculate percentage score
        int score = totalPoints > 0 ? (int) Math.round((earnedPoints * 100.0) / totalPoints) : 0;
        
        submission.setScore(score);
        submission.setAutoGraded(true);
        submission.setStatus(Submission.SubmissionStatus.AUTO_GRADED);
        
        // Add feedback
        String feedback = String.format("Auto-graded: %d/%d points earned (%.1f%%)", 
                                       earnedPoints, totalPoints, (earnedPoints * 100.0) / totalPoints);
        
        if (score >= assignment.getPassingScore()) {
            feedback += " - PASSED";
        } else {
            feedback += " - FAILED (Passing score: " + assignment.getPassingScore() + "%)";
        }
        
        submission.setTeacherFeedback(feedback);
    }
    
    /**
     * Auto-grade a code submission
     */
    public void gradeCodeSubmission(Submission submission, Assignment assignment) {
        if (assignment.getType() != Assignment.AssignmentType.CODE) {
            throw new IllegalArgumentException("Assignment is not a code assignment");
        }
        
        String code = submission.getCode();
        String language = submission.getProgrammingLanguage();
        List<Assignment.TestCase> testCases = assignment.getTestCases();
        
        try {
            // Execute code against test cases
            List<Submission.TestResult> testResults = judge0Service.executeCode(
                code, 
                language, 
                testCases, 
                assignment.getTimeLimit()
            );
            
            submission.setTestResults(testResults);
            
            // Calculate score
            int totalPoints = 0;
            int earnedPoints = 0;
            int passedCount = 0;
            
            for (Submission.TestResult result : testResults) {
                totalPoints += result.getPoints();
                if (result.isPassed()) {
                    earnedPoints += result.getPoints();
                    passedCount++;
                }
            }
            
            submission.setPassedTests(passedCount);
            submission.setTotalTests(testResults.size());
            
            // Calculate percentage score
            int score = totalPoints > 0 ? (int) Math.round((earnedPoints * 100.0) / totalPoints) : 0;
            submission.setScore(score);
            submission.setAutoGraded(true);
            submission.setStatus(Submission.SubmissionStatus.AUTO_GRADED);
            
            // Generate feedback
            String feedback = String.format("Auto-graded: Passed %d/%d test cases (%d%%)", 
                                           passedCount, testResults.size(), score);
            submission.setTeacherFeedback(feedback);
            
        } catch (Exception e) {
            submission.setCompilationError(e.getMessage());
            submission.setScore(0);
            submission.setAutoGraded(true);
            submission.setStatus(Submission.SubmissionStatus.AUTO_GRADED);
            submission.setTeacherFeedback("Execution failed: " + e.getMessage());
        }
    }
}
