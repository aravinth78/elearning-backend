package com.elearning.dto;

import java.util.List;

public class SubmitExamRequest {
    
    private List<AnswerDTO> answers;
    
    public List<AnswerDTO> getAnswers() {
        return answers;
    }
    
    public void setAnswers(List<AnswerDTO> answers) {
        this.answers = answers;
    }
    
    public static class AnswerDTO {
        private String questionId;
        private String questionType;
        private Integer selectedOptionIndex;
        private String codeSubmission;
        private String selectedLanguage;
        private String textAnswer;
        
        // Getters and setters
        public String getQuestionId() { return questionId; }
        public void setQuestionId(String questionId) { this.questionId = questionId; }
        
        public String getQuestionType() { return questionType; }
        public void setQuestionType(String questionType) { this.questionType = questionType; }
        
        public Integer getSelectedOptionIndex() { return selectedOptionIndex; }
        public void setSelectedOptionIndex(Integer selectedOptionIndex) { this.selectedOptionIndex = selectedOptionIndex; }
        
        public String getCodeSubmission() { return codeSubmission; }
        public void setCodeSubmission(String codeSubmission) { this.codeSubmission = codeSubmission; }
        
        public String getSelectedLanguage() { return selectedLanguage; }
        public void setSelectedLanguage(String selectedLanguage) { this.selectedLanguage = selectedLanguage; }
        
        public String getTextAnswer() { return textAnswer; }
        public void setTextAnswer(String textAnswer) { this.textAnswer = textAnswer; }
    }
}
