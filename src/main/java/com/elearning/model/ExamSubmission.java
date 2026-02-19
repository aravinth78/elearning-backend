package com.elearning.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "examSubmissions")
public class ExamSubmission {
    
    @Id
    private String id;
    private String examId;
    private String studentId;
    private String studentName;
    
    // Submission details
    private List<Answer> answers = new ArrayList<>();
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    
    // Grading
    private int autoGradedMarks = 0;    // Marks from quiz + coding questions
    private int manualGradedMarks = 0;  // Marks from text questions (teacher graded)
    private int totalMarks = 0;
    private int maxMarks = 0;
    
    private boolean isGraded = false;    // All questions graded
    private boolean resultsPublished = false;  // Results visible to student
    private String feedback;             // Teacher's overall feedback
    
    public enum AnswerStatus {
        CORRECT,
        INCORRECT,
        PARTIAL,
        PENDING_REVIEW  // For text answers awaiting teacher review
    }
    
    public static class Answer {
        private String questionId;
        private Exam.QuestionType questionType;
        
        // Student's answer (different format based on question type)
        private Integer selectedOptionIndex;  // For QUIZ
        private String codeSubmission;        // For CODING
        private String selectedLanguage;      // Student's chosen language for CODING
        private String textAnswer;            // For TEXT
        
        // Grading
        private int marksAwarded = 0;
        private int maxMarks;
        private AnswerStatus status = AnswerStatus.PENDING_REVIEW;
        
        // For coding questions
        private List<TestCaseResult> testResults;
        
        // For manual grading
        private String teacherComment;
        
        // Getters and setters
        public String getQuestionId() { return questionId; }
        public void setQuestionId(String questionId) { this.questionId = questionId; }
        
        public Exam.QuestionType getQuestionType() { return questionType; }
        public void setQuestionType(Exam.QuestionType questionType) { this.questionType = questionType; }
        
        public Integer getSelectedOptionIndex() { return selectedOptionIndex; }
        public void setSelectedOptionIndex(Integer selectedOptionIndex) { this.selectedOptionIndex = selectedOptionIndex; }
        
        public String getCodeSubmission() { return codeSubmission; }
        public void setCodeSubmission(String codeSubmission) { this.codeSubmission = codeSubmission; }
        
        public String getSelectedLanguage() { return selectedLanguage; }
        public void setSelectedLanguage(String selectedLanguage) { this.selectedLanguage = selectedLanguage; }
        
        public String getTextAnswer() { return textAnswer; }
        public void setTextAnswer(String textAnswer) { this.textAnswer = textAnswer; }
        
        public int getMarksAwarded() { return marksAwarded; }
        public void setMarksAwarded(int marksAwarded) { this.marksAwarded = marksAwarded; }
        
        public int getMaxMarks() { return maxMarks; }
        public void setMaxMarks(int maxMarks) { this.maxMarks = maxMarks; }
        
        public AnswerStatus getStatus() { return status; }
        public void setStatus(AnswerStatus status) { this.status = status; }
        
        public List<TestCaseResult> getTestResults() { return testResults; }
        public void setTestResults(List<TestCaseResult> testResults) { this.testResults = testResults; }
        
        public String getTeacherComment() { return teacherComment; }
        public void setTeacherComment(String teacherComment) { this.teacherComment = teacherComment; }
    }
    
    public static class TestCaseResult {
        private String input;
        private String expectedOutput;
        private String actualOutput;
        private boolean passed;
        private String errorMessage;
        
        public TestCaseResult() {}
        
        // Getters and setters
        public String getInput() { return input; }
        public void setInput(String input) { this.input = input; }
        
        public String getExpectedOutput() { return expectedOutput; }
        public void setExpectedOutput(String expectedOutput) { this.expectedOutput = expectedOutput; }
        
        public String getActualOutput() { return actualOutput; }
        public void setActualOutput(String actualOutput) { this.actualOutput = actualOutput; }
        
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
        
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    }
    
    // Main class getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getExamId() { return examId; }
    public void setExamId(String examId) { this.examId = examId; }
    
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    
    public List<Answer> getAnswers() { return answers; }
    public void setAnswers(List<Answer> answers) { this.answers = answers; }
    
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    
    public int getAutoGradedMarks() { return autoGradedMarks; }
    public void setAutoGradedMarks(int autoGradedMarks) { this.autoGradedMarks = autoGradedMarks; }
    
    public int getManualGradedMarks() { return manualGradedMarks; }
    public void setManualGradedMarks(int manualGradedMarks) { this.manualGradedMarks = manualGradedMarks; }
    
    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }
    
    public int getMaxMarks() { return maxMarks; }
    public void setMaxMarks(int maxMarks) { this.maxMarks = maxMarks; }
    
    public boolean isGraded() { return isGraded; }
    public void setGraded(boolean graded) { isGraded = graded; }
    
    public boolean isResultsPublished() { return resultsPublished; }
    public void setResultsPublished(boolean resultsPublished) { this.resultsPublished = resultsPublished; }
    
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
}
