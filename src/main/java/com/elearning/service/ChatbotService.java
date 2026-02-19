package com.elearning.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChatbotService {
    
    @Autowired
    private GroqService groqService;
    
    public String getChatResponse(String userMessage, String courseContext) {
        return groqService.getChatResponse(userMessage, courseContext);
    }
    
    public List<String> getCourseSuggestions(String studentQuery) {
        List<String> suggestions = new ArrayList<>();
        
        String prompt = "Based on the student's interest: '" + studentQuery + 
                "', suggest 5 relevant online course topics. Return only the topic names, one per line.";
        
        String response = groqService.getChatResponse(prompt, null);
        String[] lines = response.split("\n");
        
        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("Based on") && !line.startsWith("Here")) {
                line = line.replaceAll("^\\d+\\.\\s*", "").replaceAll("^-\\s*", "");
                if (!line.isEmpty()) {
                    suggestions.add(line);
                }
            }
        }
        
        return suggestions;
    }
}
