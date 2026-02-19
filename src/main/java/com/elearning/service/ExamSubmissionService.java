package com.elearning.service;

import com.elearning.dto.SubmitExamRequest;
import com.elearning.exception.InvalidCouponException;
import com.elearning.model.Exam;
import com.elearning.model.ExamSubmission;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.repository.ExamSubmissionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ExamSubmissionService {
    
    @Autowired
    private ExamSubmissionRepository submissionRepository;
    
    @Autowired
    private ExamService examService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private NotificationService notificationService;
    
    public ExamSubmission startExam(String examId, String studentId, String couponCode) {
        User student = userService.getUserById(studentId);
        Exam exam = examService.getExamById(examId);
        
        // Check if already started (not submitted yet)
        Optional<ExamSubmission> existing = submissionRepository.findByExamIdAndStudentId(examId, studentId);
        if (existing.isPresent()) {
            ExamSubmission existingSubmission = existing.get();
            
            // If already submitted (has submittedAt), don't allow restart
            if (existingSubmission.getSubmittedAt() != null) {
                System.out.println("⚠️ Student already submitted this exam");
                throw new RuntimeException("You have already completed and submitted this exam");
            }
            
            // If started but not submitted, return the existing submission
            System.out.println("✓ Returning existing exam session for student: " + student.getEmail());
            return existingSubmission;
        }
        
        // Validate payment or coupon for paid exams
        if (exam.getFee() > 0) {
            System.out.println("=== COUPON VALIDATION ===");
            System.out.println("Exam: " + exam.getTitle());
            System.out.println("Exam Coupon Code: '" + exam.getCouponCode() + "'");
            System.out.println("Provided Coupon Code: '" + couponCode + "'");
            
            // If exam has a coupon code, validate it
            if (exam.getCouponCode() != null && !exam.getCouponCode().isEmpty()) {
                if (couponCode == null || couponCode.trim().isEmpty()) {
                    System.out.println("❌ Coupon code is missing");
                    throw new InvalidCouponException("Coupon code is required for this exam");
                }
                
                if (!couponCode.trim().equalsIgnoreCase(exam.getCouponCode().trim())) {
                    System.out.println("❌ Coupon code mismatch!");
                    System.out.println("Expected: '" + exam.getCouponCode().trim() + "'");
                    System.out.println("Received: '" + couponCode.trim() + "'");
                    throw new InvalidCouponException("Invalid coupon code");
                }
                
                System.out.println("✓ Valid coupon code applied for exam: " + exam.getTitle());
            } else {
                // No coupon configured - payment required (not implemented in this flow)
                System.out.println("❌ No coupon configured - payment required");
                throw new RuntimeException("Payment required for this exam. Please contact administrator.");
            }
        }
        
        // Create new exam submission
        ExamSubmission submission = new ExamSubmission();
        submission.setExamId(examId);
        submission.setStudentId(studentId);
        submission.setStudentName(student.getFullName());
        submission.setStartedAt(LocalDateTime.now());
        submission.setMaxMarks(exam.getTotalMarks());
        
        System.out.println("✓ New exam session created for student: " + student.getEmail());
        return submissionRepository.save(submission);
    }
    
    public ExamSubmission submitExam(String submissionId, List<SubmitExamRequest.AnswerDTO> answerDTOs) {
        ExamSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        if (submission.getSubmittedAt() != null) {
            throw new RuntimeException("Exam already submitted");
        }
        
        Exam exam = examService.getExamById(submission.getExamId());
        
        // Convert DTOs to model objects
        List<ExamSubmission.Answer> answers = answerDTOs.stream().map(dto -> {
            ExamSubmission.Answer answer = new ExamSubmission.Answer();
            answer.setQuestionId(dto.getQuestionId());
            answer.setSelectedOptionIndex(dto.getSelectedOptionIndex());
            answer.setCodeSubmission(dto.getCodeSubmission());
            answer.setSelectedLanguage(dto.getSelectedLanguage());
            answer.setTextAnswer(dto.getTextAnswer());
            
            // Convert questionType string to enum
            if (dto.getQuestionType() != null) {
                try {
                    answer.setQuestionType(Exam.QuestionType.valueOf(dto.getQuestionType().toUpperCase()));
                } catch (IllegalArgumentException e) {
                    // Default to QUIZ if unknown type
                    answer.setQuestionType(Exam.QuestionType.QUIZ);
                }
            }
            
            return answer;
        }).collect(Collectors.toList());
        
        submission.setAnswers(answers);
        submission.setSubmittedAt(LocalDateTime.now());
        
        // Auto-grade quiz and coding questions
        autoGradeSubmission(submission, exam);
        
        // Check if all questions are auto-gradable (no text questions)
        boolean hasTextQuestions = exam.getQuestions().stream()
                .anyMatch(q -> q.getType() == Exam.QuestionType.TEXT);
        
        if (!hasTextQuestions) {
            submission.setGraded(true);
            submission.setTotalMarks(submission.getAutoGradedMarks());
        }
        
        ExamSubmission saved = submissionRepository.save(submission);
        
        // Notify teacher about new submission
        notificationService.createNotification(
            exam.getCreatorId(),
            Notification.NotificationType.EXAM_SUBMITTED,
            "New Exam Submission",
            submission.getStudentName() + " submitted " + exam.getTitle(),
            exam.getId(),
            "EXAM"
        );
        
        return saved;
    }
    
    private void autoGradeSubmission(ExamSubmission submission, Exam exam) {
        int autoGradedMarks = 0;
        
        for (ExamSubmission.Answer answer : submission.getAnswers()) {
            Exam.Question question = exam.getQuestions().stream()
                    .filter(q -> q.getId().equals(answer.getQuestionId()))
                    .findFirst()
                    .orElse(null);
            
            if (question == null) continue;
            
            answer.setMaxMarks(question.getPoints());
            
            if (question.getType() == Exam.QuestionType.QUIZ) {
                gradeQuizQuestion(answer, question);
                autoGradedMarks += answer.getMarksAwarded();
            } else if (question.getType() == Exam.QuestionType.CODING) {
                gradeCodingQuestion(answer, question);
                autoGradedMarks += answer.getMarksAwarded();
            }
            // TEXT questions remain PENDING_REVIEW
        }
        
        submission.setAutoGradedMarks(autoGradedMarks);
    }
    
    private void gradeQuizQuestion(ExamSubmission.Answer answer, Exam.Question question) {
        if (answer.getSelectedOptionIndex() != null && 
            answer.getSelectedOptionIndex() == question.getCorrectAnswerIndex()) {
            answer.setMarksAwarded(question.getPoints());
            answer.setStatus(ExamSubmission.AnswerStatus.CORRECT);
        } else {
            answer.setMarksAwarded(0);
            answer.setStatus(ExamSubmission.AnswerStatus.INCORRECT);
        }
    }
    
    private void gradeCodingQuestion(ExamSubmission.Answer answer, Exam.Question question) {
        List<ExamSubmission.TestCaseResult> results = new ArrayList<>();
        int passedTests = 0;
        int totalTests = question.getTestCases().size();
        
        // Get the language student chose from the allowed languages
        String selectedLanguage = answer.getSelectedLanguage();
        
        for (Exam.TestCase testCase : question.getTestCases()) {
            ExamSubmission.TestCaseResult result = runTestCase(
                answer.getCodeSubmission(), 
                testCase.getInput(), 
                testCase.getExpectedOutput(),
                selectedLanguage
            );
            results.add(result);
            if (result.isPassed()) {
                passedTests++;
            }
        }
        
        answer.setTestResults(results);
        
        // Award marks proportionally
        double percentage = (double) passedTests / totalTests;
        int marksAwarded = (int) (question.getPoints() * percentage);
        answer.setMarksAwarded(marksAwarded);
        
        if (passedTests == totalTests) {
            answer.setStatus(ExamSubmission.AnswerStatus.CORRECT);
        } else if (passedTests > 0) {
            answer.setStatus(ExamSubmission.AnswerStatus.PARTIAL);
        } else {
            answer.setStatus(ExamSubmission.AnswerStatus.INCORRECT);
        }
    }
    
    private ExamSubmission.TestCaseResult runTestCase(String code, String input, String expectedOutput, String language) {
        ExamSubmission.TestCaseResult result = new ExamSubmission.TestCaseResult();
        result.setInput(input);
        result.setExpectedOutput(expectedOutput);
        
        try {
            String actualOutput = "";
            
            if ("javascript".equalsIgnoreCase(language)) {
                // Use JavaScript engine
                ScriptEngineManager manager = new ScriptEngineManager();
                ScriptEngine engine = manager.getEngineByName("JavaScript");
                Object output = engine.eval(code + "\n" + input);
                actualOutput = output != null ? output.toString().trim() : "";
            } else if ("python".equalsIgnoreCase(language)) {
                // Run Python code (requires Python installed)
                actualOutput = runPythonCode(code, input);
            } else if ("java".equalsIgnoreCase(language)) {
                // Run Java code (compile and execute)
                actualOutput = runJavaCode(code, input);
            }
            
            result.setActualOutput(actualOutput);
            result.setPassed(actualOutput.equals(expectedOutput.trim()));
            
        } catch (Exception e) {
            result.setActualOutput("");
            result.setErrorMessage(e.getMessage());
            result.setPassed(false);
        }
        
        return result;
    }
    
    private String runPythonCode(String code, String input) throws Exception {
        File tempFile = File.createTempFile("code", ".py");
        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write(code);
        }
        
        ProcessBuilder pb = new ProcessBuilder("python", tempFile.getAbsolutePath());
        Process process = pb.start();
        
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        
        tempFile.delete();
        return output.toString().trim();
    }
    
    private String runJavaCode(String code, String input) throws Exception {
        // Extract class name
        String className = "Solution";
        
        File tempFile = File.createTempFile(className, ".java");
        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write(code);
        }
        
        // Compile
        ProcessBuilder compilePb = new ProcessBuilder("javac", tempFile.getAbsolutePath());
        Process compileProcess = compilePb.start();
        compileProcess.waitFor();
        
        // Run
        ProcessBuilder runPb = new ProcessBuilder("java", "-cp", tempFile.getParent(), className);
        Process runProcess = runPb.start();
        
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = runProcess.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(runProcess.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        
        tempFile.delete();
        new File(tempFile.getParent(), className + ".class").delete();
        
        return output.toString().trim();
    }
    
    public ExamSubmission gradeTextAnswer(String submissionId, String questionId, int marks, String comment) {
        return gradeAnswer(submissionId, questionId, marks, comment);
    }
    
    public ExamSubmission gradeAnswer(String submissionId, String questionId, int marks, String comment) {
        ExamSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        ExamSubmission.Answer answer = submission.getAnswers().stream()
                .filter(a -> a.getQuestionId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Answer not found"));
        
        answer.setMarksAwarded(marks);
        answer.setTeacherComment(comment);
        answer.setStatus(marks == answer.getMaxMarks() ? 
                ExamSubmission.AnswerStatus.CORRECT : 
                (marks > 0 ? ExamSubmission.AnswerStatus.PARTIAL : ExamSubmission.AnswerStatus.INCORRECT));
        
        // Recalculate total marks from all answers
        int totalMarks = submission.getAnswers().stream()
                .mapToInt(ExamSubmission.Answer::getMarksAwarded)
                .sum();
        
        submission.setTotalMarks(totalMarks);
        
        // Separate manual vs auto marks for tracking
        int manualMarks = submission.getAnswers().stream()
                .filter(a -> a.getQuestionType() == Exam.QuestionType.TEXT)
                .mapToInt(ExamSubmission.Answer::getMarksAwarded)
                .sum();
        submission.setManualGradedMarks(manualMarks);
        
        int autoMarks = submission.getAnswers().stream()
                .filter(a -> a.getQuestionType() != Exam.QuestionType.TEXT)
                .mapToInt(ExamSubmission.Answer::getMarksAwarded)
                .sum();
        submission.setAutoGradedMarks(autoMarks);
        
        // Check if all questions are graded
        boolean allGraded = submission.getAnswers().stream()
                .allMatch(a -> a.getStatus() != ExamSubmission.AnswerStatus.PENDING_REVIEW);
        
        if (allGraded) {
            submission.setGraded(true);
        }
        
        return submissionRepository.save(submission);
    }
    
    public ExamSubmission markAsGraded(String submissionId) {
        ExamSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        // Recalculate total marks
        int totalMarks = submission.getAnswers().stream()
                .mapToInt(ExamSubmission.Answer::getMarksAwarded)
                .sum();
        
        submission.setTotalMarks(totalMarks);
        submission.setGraded(true);
        
        // Set all pending answers to graded
        submission.getAnswers().forEach(answer -> {
            if (answer.getStatus() == ExamSubmission.AnswerStatus.PENDING_REVIEW) {
                answer.setStatus(answer.getMarksAwarded() == answer.getMaxMarks() ?
                        ExamSubmission.AnswerStatus.CORRECT :
                        (answer.getMarksAwarded() > 0 ? ExamSubmission.AnswerStatus.PARTIAL : ExamSubmission.AnswerStatus.INCORRECT));
            }
        });
        
        return submissionRepository.save(submission);
    }
    
    public ExamSubmission publishResults(String submissionId, String feedback) {
        ExamSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        // Auto-calculate total marks from all answers if not already set
        if (submission.getTotalMarks() == 0) {
            int totalMarks = submission.getAnswers().stream()
                    .mapToInt(ExamSubmission.Answer::getMarksAwarded)
                    .sum();
            submission.setTotalMarks(totalMarks);
        }
        
        // Mark as graded if publishing (teacher is finalizing)
        if (!submission.isGraded()) {
            submission.setGraded(true);
            // Update status of any pending answers
            submission.getAnswers().forEach(answer -> {
                if (answer.getStatus() == ExamSubmission.AnswerStatus.PENDING_REVIEW) {
                    answer.setStatus(answer.getMarksAwarded() == answer.getMaxMarks() ?
                            ExamSubmission.AnswerStatus.CORRECT :
                            (answer.getMarksAwarded() > 0 ? ExamSubmission.AnswerStatus.PARTIAL : ExamSubmission.AnswerStatus.INCORRECT));
                }
            });
        }
        
        submission.setFeedback(feedback);
        submission.setResultsPublished(true);
        ExamSubmission saved = submissionRepository.save(submission);
        
        Exam exam = examService.getExamById(submission.getExamId());
        
        // Notify student about results
        notificationService.createNotification(
            submission.getStudentId(),
            Notification.NotificationType.EXAM_RESULT,
            "Exam Results Published",
            "Your results for " + exam.getTitle() + " are now available. Score: " + submission.getTotalMarks() + "/" + submission.getMaxMarks(),
            submission.getExamId(),
            "EXAM"
        );
        
        // Check if student passed and notify about certificate availability
        double percentage = (submission.getTotalMarks() * 100.0) / submission.getMaxMarks();
        if (percentage >= exam.getPassingScore()) {
            notificationService.createNotification(
                submission.getStudentId(),
                Notification.NotificationType.CERTIFICATE_AVAILABLE,
                "🎉 Certificate Available!",
                "Congratulations! You passed " + exam.getTitle() + " with " + String.format("%.1f", percentage) + "%. Your certificate is now available for download.",
                submission.getExamId(),
                "CERTIFICATE"
            );
        }
        
        return saved;
    }
    
    public List<ExamSubmission> getSubmissionsByExam(String examId) {
        return submissionRepository.findByExamId(examId);
    }
    
    public List<ExamSubmission> getSubmissionsByStudent(String studentId) {
        return submissionRepository.findByStudentId(studentId);
    }
    
    public ExamSubmission getSubmission(String submissionId) {
        return submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
    }
    
    public List<ExamSubmission> getPendingGrading(String examId) {
        return submissionRepository.findByExamIdAndIsGraded(examId, false);
    }
    
    public void revokeSubmission(String submissionId) {
        ExamSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
        
        Exam exam = examService.getExamById(submission.getExamId());
        String studentName = submission.getStudentName();
        String studentId = submission.getStudentId();
        
        // Delete the submission to allow retake
        submissionRepository.deleteById(submissionId);
        
        // Notify student that they can retake the exam
        notificationService.createNotification(
            studentId,
            Notification.NotificationType.EXAM_RESULT,
            "Exam Submission Revoked",
            "Your submission for " + exam.getTitle() + " has been revoked. You can now retake the exam.",
            exam.getId(),
            "EXAM"
        );
        
        System.out.println("✓ Revoked submission for student: " + studentName + " on exam: " + exam.getTitle());
    }
    
    public ExamSubmission getStudentSubmission(String examId, String studentId) {
        return submissionRepository.findByExamIdAndStudentId(examId, studentId).orElse(null);
    }
    
    public Map<String, Object> runCodeAgainstTestCases(String code, String language, String examId, String questionId) {
        Map<String, Object> result = new HashMap<>();
        
        Exam exam = examService.getExamById(examId);
        Exam.Question question = exam.getQuestions().stream()
                .filter(q -> q.getId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Question not found"));
        
        List<Map<String, Object>> publicResults = new ArrayList<>();
        List<Map<String, Object>> privateResults = new ArrayList<>();
        
        int publicPassed = 0;
        int publicTotal = 0;
        int privatePassed = 0;
        int privateTotal = 0;
        
        for (Exam.TestCase testCase : question.getTestCases()) {
            ExamSubmission.TestCaseResult testResult = runTestCase(code, testCase.getInput(), testCase.getExpectedOutput(), language);
            
            Map<String, Object> testInfo = new HashMap<>();
            testInfo.put("passed", testResult.isPassed());
            
            if (testCase.isHidden()) {
                // For hidden test cases, don't reveal input/output
                testInfo.put("isHidden", true);
                testInfo.put("testNumber", privateTotal + 1);
                privateResults.add(testInfo);
                privateTotal++;
                if (testResult.isPassed()) privatePassed++;
            } else {
                // For public test cases, show full details
                testInfo.put("isHidden", false);
                testInfo.put("testNumber", publicTotal + 1);
                testInfo.put("input", testCase.getInput());
                testInfo.put("expectedOutput", testCase.getExpectedOutput());
                testInfo.put("actualOutput", testResult.getActualOutput());
                testInfo.put("errorMessage", testResult.getErrorMessage());
                publicResults.add(testInfo);
                publicTotal++;
                if (testResult.isPassed()) publicPassed++;
            }
        }
        
        result.put("publicTestCases", publicResults);
        result.put("privateTestCases", privateResults);
        result.put("publicPassed", publicPassed);
        result.put("publicTotal", publicTotal);
        result.put("privatePassed", privatePassed);
        result.put("privateTotal", privateTotal);
        result.put("allPassed", (publicPassed + privatePassed) == (publicTotal + privateTotal));
        
        return result;
    }
}
