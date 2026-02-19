package com.elearning.service;

import com.elearning.model.Module;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class GroqService {
    
    @Value("${groq.api.key}")
    private String groqApiKey;
    
    @Value("${groq.api.url}")
    private String groqApiUrl;
    
    private final OkHttpClient client = new OkHttpClient();
    
    /**
     * Auto-generate 10 MCQ quiz questions based on module title and description
     */
    public List<Module.Quiz> generateQuizQuestions(String moduleTitle, String moduleDescription) {
        List<Module.Quiz> quizzes = new ArrayList<>();
        
        try {
            String prompt = buildQuizPrompt(moduleTitle, moduleDescription);
            
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", "You are an expert educational content creator. Generate quiz questions in JSON format only."));
            messages.put(new JSONObject()
                    .put("role", "user")
                    .put("content", prompt));
            
            JSONObject requestBody = new JSONObject()
                    .put("model", "llama-3.3-70b-versatile")
                    .put("messages", messages)
                    .put("temperature", 0.7)
                    .put("max_tokens", 2048);
            
            Request request = new Request.Builder()
                    .url(groqApiUrl)
                    .addHeader("Authorization", "Bearer " + groqApiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(
                            requestBody.toString(),
                            MediaType.parse("application/json")
                    ))
                    .build();
            
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    System.err.println("Groq API error: " + response);
                    return quizzes;
                }
                
                String responseBody = response.body().string();
                JSONObject jsonResponse = new JSONObject(responseBody);
                
                String content = jsonResponse
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
                
                // Parse the JSON content to extract quiz questions
                quizzes = parseQuizQuestionsFromResponse(content);
            }
            
        } catch (Exception e) {
            System.err.println("Error generating quiz questions: " + e.getMessage());
            e.printStackTrace();
        }
        
        return quizzes;
    }
    
    private String buildQuizPrompt(String moduleTitle, String moduleDescription) {
        // Truncate description to avoid token limits
        String desc = moduleDescription;
        if (desc != null && desc.length() > 200) {
            desc = desc.substring(0, 200);
        }
        
        return "Generate exactly 10 multiple-choice quiz questions about: " + moduleTitle + "\n\n" +
                "Requirements:\n" +
                "1. Create 10 questions testing understanding of " + moduleTitle + "\n" +
                "2. Each question must have exactly 4 options\n" +
                "3. Only one option is correct\n" +
                "4. Each question worth 10 points\n\n" +
                "Return ONLY a JSON array (no markdown, no extra text):\n" +
                "[{\"question\":\"...\",\"options\":[\"A\",\"B\",\"C\",\"D\"],\"correctAnswerIndex\":0,\"points\":10}]";
    }
    
    private List<Module.Quiz> parseQuizQuestionsFromResponse(String content) {
        List<Module.Quiz> quizzes = new ArrayList<>();
        
        try {
            // Remove markdown code blocks if present
            content = content.trim();
            if (content.startsWith("```json")) {
                content = content.substring(7);
            } else if (content.startsWith("```")) {
                content = content.substring(3);
            }
            if (content.endsWith("```")) {
                content = content.substring(0, content.length() - 3);
            }
            content = content.trim();
            
            JSONArray questionsArray = new JSONArray(content);
            
            for (int i = 0; i < questionsArray.length() && i < 10; i++) {
                JSONObject questionObj = questionsArray.getJSONObject(i);
                
                Module.Quiz quiz = new Module.Quiz();
                quiz.setId(UUID.randomUUID().toString());
                quiz.setQuestion(questionObj.getString("question"));
                
                // Parse options
                JSONArray optionsArray = questionObj.getJSONArray("options");
                List<String> options = new ArrayList<>();
                for (int j = 0; j < optionsArray.length(); j++) {
                    options.add(optionsArray.getString(j));
                }
                quiz.setOptions(options);
                
                quiz.setCorrectAnswerIndex(questionObj.getInt("correctAnswerIndex"));
                quiz.setPoints(questionObj.optInt("points", 10));
                
                quizzes.add(quiz);
            }
            
        } catch (Exception e) {
            System.err.println("Error parsing quiz questions: " + e.getMessage());
            e.printStackTrace();
        }
        
        return quizzes;
    }
    
    /**
     * Get AI chat response for chatbot functionality
     */
    public String getChatResponse(String userMessage, String context) {
        try {
            String systemPrompt = "You are a helpful AI assistant for an e-learning platform using Llama model. " +
                    "Help students understand course materials, answer questions, and provide clear explanations.";
            
            if (context != null && !context.isEmpty()) {
                systemPrompt += " Context: " + context;
            }
            
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", systemPrompt));
            messages.put(new JSONObject()
                    .put("role", "user")
                    .put("content", userMessage));
            
            JSONObject requestBody = new JSONObject()
                    .put("model", "llama-3.3-70b-versatile")
                    .put("messages", messages)
                    .put("temperature", 0.7)
                    .put("max_tokens", 1024);
            
            Request request = new Request.Builder()
                    .url(groqApiUrl)
                    .addHeader("Authorization", "Bearer " + groqApiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(
                            requestBody.toString(),
                            MediaType.parse("application/json")
                    ))
                    .build();
            
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    throw new IOException("Groq API error: " + response);
                }
                
                String responseBody = response.body().string();
                JSONObject jsonResponse = new JSONObject(responseBody);
                
                return jsonResponse
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
            }
            
        } catch (Exception e) {
            System.err.println("Error getting chat response: " + e.getMessage());
            e.printStackTrace();
            return "I'm having trouble processing your request. Please try again.";
        }
    }
    
    /**
     * Generate concise skills summary for certificate based on course content
     */
    public String generateCertificateSkillsSummary(String courseTitle, String courseDescription, String modulesList) {
        try {
            String prompt = String.format(
                "Create a concise 2-3 line professional summary of skills covered in the course '%s'. " +
                "Modules include: %s. " +
                "Focus on technical skills, competencies, and key learning outcomes. " +
                "Write in a formal tone suitable for a certificate. " +
                "Do not use bullet points - write as flowing sentences. " +
                "Maximum 250 characters.",
                courseTitle,
                modulesList.length() > 300 ? modulesList.substring(0, 300) + "..." : modulesList
            );
            
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", "You are an expert at summarizing educational content for professional certificates. Be concise and formal."));
            messages.put(new JSONObject()
                    .put("role", "user")
                    .put("content", prompt));
            
            JSONObject requestBody = new JSONObject()
                    .put("model", "llama-3.3-70b-versatile")
                    .put("messages", messages)
                    .put("temperature", 0.5)
                    .put("max_tokens", 200);
            
            Request request = new Request.Builder()
                    .url(groqApiUrl)
                    .addHeader("Authorization", "Bearer " + groqApiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(
                            requestBody.toString(),
                            MediaType.parse("application/json")
                    ))
                    .build();
            
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    System.err.println("Groq API error: " + response);
                    return null;
                }
                
                String responseBody = response.body().string();
                JSONObject jsonResponse = new JSONObject(responseBody);
                
                String content = jsonResponse
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content");
                
                // Clean up response
                content = content.trim()
                        .replaceAll("^\"|\"$", "")
                        .replaceAll("\\n", " ")
                        .replaceAll("\\s+", " ");
                
                // Limit length
                if (content.length() > 250) {
                    content = content.substring(0, 247) + "...";
                }
                
                return content;
            }
            
        } catch (Exception e) {
            System.err.println("Error generating skills summary: " + e.getMessage());
            return null;
        }
    }
}
