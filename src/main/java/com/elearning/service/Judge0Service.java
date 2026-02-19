package com.elearning.service;

import com.elearning.model.Assignment;
import com.elearning.model.Submission;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@RequiredArgsConstructor
public class Judge0Service {
    
    @Value("${judge0.api.url:https://ce.judge0.com}")
    private String judge0ApiUrl;
    
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // Judge0 Language IDs
    private static final Map<String, Integer> LANGUAGE_IDS = Map.of(
        "java", 62,      // Java (OpenJDK 13.0.1)
        "python", 71,    // Python (3.8.1)
        "javascript", 63, // JavaScript (Node.js 12.14.0)
        "c", 50,         // C (GCC 9.2.0)
        "cpp", 54        // C++ (GCC 9.2.0)
    );
    
    public List<Submission.TestResult> executeCode(String code, String language, 
                                                    List<Assignment.TestCase> testCases, 
                                                    int timeLimit) {
        List<Submission.TestResult> results = new ArrayList<>();
        
        Integer languageId = LANGUAGE_IDS.get(language.toLowerCase());
        if (languageId == null) {
            Submission.TestResult errorResult = new Submission.TestResult();
            errorResult.setPassed(false);
            errorResult.setError("Unsupported language: " + language);
            results.add(errorResult);
            return results;
        }
        
        for (Assignment.TestCase testCase : testCases) {
            Submission.TestResult result = executeTestCase(code, languageId, testCase, timeLimit);
            results.add(result);
        }
        
        return results;
    }
    
    private Submission.TestResult executeTestCase(String code, int languageId, 
                                                   Assignment.TestCase testCase, 
                                                   int timeLimit) {
        Submission.TestResult result = new Submission.TestResult();
        result.setInput(testCase.getInput());
        result.setExpectedOutput(testCase.getExpectedOutput());
        result.setPoints(testCase.getPoints());
        
        try {
            // Submit code to Judge0 and get immediate result
            JsonNode executionResult = submitCodeAndWait(code, languageId, testCase.getInput(), timeLimit);
            
            if (executionResult == null) {
                result.setPassed(false);
                result.setError("Failed to execute code");
                return result;
            }
            
            // Parse result
            parseExecutionResult(executionResult, testCase, result);
            
        } catch (Exception e) {
            result.setPassed(false);
            result.setError("Execution error: " + e.getMessage());
        }
        
        return result;
    }
    
    private JsonNode submitCodeAndWait(String code, int languageId, String input, int timeLimit) {
        try {
            // Use wait=true for synchronous response (Judge0 CE supports this)
            String url = judge0ApiUrl + "/submissions?base64_encoded=false&wait=true";
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            // Judge0 CE has max cpu_time_limit of 20 seconds
            int validTimeLimit = Math.min(timeLimit, 20);
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("source_code", code);
            requestBody.put("language_id", languageId);
            requestBody.put("stdin", input != null ? input : "");
            requestBody.put("cpu_time_limit", validTimeLimit);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.POST, request, String.class
            );
            
            // With wait=true, we get the full result immediately
            if (response.getStatusCode() == HttpStatus.OK || response.getStatusCode() == HttpStatus.CREATED) {
                return objectMapper.readTree(response.getBody());
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return null;
    }
    
    private void parseExecutionResult(JsonNode result, Assignment.TestCase testCase, 
                                      Submission.TestResult testResult) {
        if (result == null || !result.has("status")) {
            testResult.setPassed(false);
            testResult.setError("Invalid execution result");
            return;
        }
        
        JsonNode status = result.get("status");
        if (status == null || !status.has("id")) {
            testResult.setPassed(false);
            testResult.setError("Invalid status in result");
            return;
        }
        
        int statusId = status.get("id").asInt();
        
        // Status 3 = Accepted
        if (statusId == 3) {
            String output = result.has("stdout") && result.get("stdout") != null ? 
                result.get("stdout").asText().trim() : "";
            testResult.setActualOutput(output);
            
            String expectedOutput = testCase.getExpectedOutput() != null ? 
                testCase.getExpectedOutput().trim() : "";
            
            // Compare as strings (case-sensitive, exact match)
            boolean passed = output.equals(expectedOutput);
            
            testResult.setPassed(passed);
            
            if (result.has("time")) {
                double timeInSeconds = result.get("time").asDouble();
                testResult.setExecutionTime((long) (timeInSeconds * 1000)); // Convert to milliseconds
            }
        } 
        // Status 4 = Wrong Answer
        else if (statusId == 4) {
            String output = result.has("stdout") ? result.get("stdout").asText().trim() : "";
            testResult.setActualOutput(output);
            testResult.setPassed(false);
        }
        // Status 5 = Time Limit Exceeded
        else if (statusId == 5) {
            testResult.setPassed(false);
            testResult.setError("Time Limit Exceeded");
        }
        // Status 6 = Compilation Error
        else if (statusId == 6) {
            String compileOutput = result.has("compile_output") ? 
                result.get("compile_output").asText() : "";
            testResult.setPassed(false);
            testResult.setError("Compilation Error: " + compileOutput);
        }
        // Status 7-12 = Runtime Errors
        else if (statusId >= 7 && statusId <= 12) {
            String stderr = result.has("stderr") ? result.get("stderr").asText() : "";
            testResult.setPassed(false);
            testResult.setError("Runtime Error: " + stderr);
        }
        // Other statuses
        else {
            testResult.setPassed(false);
            testResult.setError("Execution failed: " + status.get("description").asText());
        }
    }
}
