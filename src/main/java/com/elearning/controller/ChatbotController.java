package com.elearning.controller;

import com.elearning.service.ChatbotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chatbot")
@CrossOrigin(origins = "*")
public class ChatbotController {
    
    @Autowired
    private ChatbotService chatbotService;
    
    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<?> chat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        String courseContext = request.get("courseContext");
        
        String response = chatbotService.getChatResponse(message, courseContext);
        return ResponseEntity.ok(Map.of("response", response));
    }
    
    @GetMapping("/suggestions")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<?> getSuggestions(@RequestParam String query) {
        List<String> suggestions = chatbotService.getCourseSuggestions(query);
        return ResponseEntity.ok(Map.of("suggestions", suggestions));
    }
}
