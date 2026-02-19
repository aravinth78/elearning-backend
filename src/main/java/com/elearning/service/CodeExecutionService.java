package com.elearning.service;

import com.elearning.model.Assignment;
import com.elearning.model.Submission;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

@Service
public class CodeExecutionService {
    
    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir") + "/code-execution/";
    private static final int MAX_EXECUTION_TIME = 10; // seconds
    
    public List<Submission.TestResult> executeCode(String code, String language, 
                                                    List<Assignment.TestCase> testCases, 
                                                    int timeLimit) {
        List<Submission.TestResult> results = new ArrayList<>();
        
        // Create temp directory
        File tempDir = new File(TEMP_DIR);
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }
        
        for (Assignment.TestCase testCase : testCases) {
            Submission.TestResult result = new Submission.TestResult();
            result.setInput(testCase.getInput());
            result.setExpectedOutput(testCase.getExpectedOutput());
            result.setPoints(testCase.getPoints());
            
            try {
                String output = executeCodeWithInput(code, language, testCase.getInput(), timeLimit);
                result.setActualOutput(output);
                
                // Compare outputs (trim whitespace for comparison)
                boolean passed = output.trim().equals(testCase.getExpectedOutput().trim());
                result.setPassed(passed);
                
            } catch (TimeoutException e) {
                result.setPassed(false);
                result.setError("Time limit exceeded");
            } catch (Exception e) {
                result.setPassed(false);
                result.setError(e.getMessage());
            }
            
            results.add(result);
        }
        
        return results;
    }
    
    private String executeCodeWithInput(String code, String language, String input, int timeLimit) 
            throws Exception {
        String sessionId = UUID.randomUUID().toString();
        String workDir = TEMP_DIR + sessionId;
        new File(workDir).mkdirs();
        
        try {
            switch (language.toLowerCase()) {
                case "java":
                    return executeJava(code, input, workDir, timeLimit);
                case "python":
                case "python3":
                    return executePython(code, input, workDir, timeLimit);
                case "javascript":
                case "js":
                case "node":
                    return executeJavaScript(code, input, workDir, timeLimit);
                case "c":
                    return executeC(code, input, workDir, timeLimit);
                case "cpp":
                case "c++":
                    return executeCpp(code, input, workDir, timeLimit);
                default:
                    throw new IllegalArgumentException("Unsupported language: " + language);
            }
        } finally {
            // Cleanup
            deleteDirectory(new File(workDir));
        }
    }
    
    private String executeJava(String code, String input, String workDir, int timeLimit) throws Exception {
        // Extract class name from code
        String className = extractJavaClassName(code);
        if (className == null) {
            className = "Solution";
            code = "public class Solution {\n" + code + "\n}";
        }
        
        // Write code to file
        String fileName = className + ".java";
        Files.write(Paths.get(workDir, fileName), code.getBytes());
        
        // Compile
        Process compileProcess = new ProcessBuilder("javac", fileName)
            .directory(new File(workDir))
            .redirectErrorStream(true)
            .start();
        
        if (!compileProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            compileProcess.destroy();
            throw new TimeoutException("Compilation timeout");
        }
        
        if (compileProcess.exitValue() != 0) {
            String error = readStream(compileProcess.getInputStream());
            throw new Exception("Compilation error: " + error);
        }
        
        // Execute
        Process runProcess = new ProcessBuilder("java", className)
            .directory(new File(workDir))
            .redirectErrorStream(false)
            .start();
        
        // Provide input
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = runProcess.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        // Wait for execution with timeout
        if (!runProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            runProcess.destroy();
            throw new TimeoutException("Execution timeout");
        }
        
        if (runProcess.exitValue() != 0) {
            String error = readStream(runProcess.getErrorStream());
            throw new Exception("Runtime error: " + error);
        }
        
        return readStream(runProcess.getInputStream());
    }
    
    private String executePython(String code, String input, String workDir, int timeLimit) throws Exception {
        String fileName = "solution.py";
        Files.write(Paths.get(workDir, fileName), code.getBytes());
        
        ProcessBuilder pb = new ProcessBuilder("python3", fileName);
        pb.directory(new File(workDir));
        pb.redirectErrorStream(false);
        
        Process process = pb.start();
        
        // Provide input
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        if (!process.waitFor(timeLimit, TimeUnit.SECONDS)) {
            process.destroy();
            throw new TimeoutException("Execution timeout");
        }
        
        if (process.exitValue() != 0) {
            String error = readStream(process.getErrorStream());
            throw new Exception("Runtime error: " + error);
        }
        
        return readStream(process.getInputStream());
    }
    
    private String executeJavaScript(String code, String input, String workDir, int timeLimit) throws Exception {
        // Wrap code to read from stdin
        String wrappedCode = "const readline = require('readline');\n" +
                           "const rl = readline.createInterface({input: process.stdin});\n" +
                           "let inputLines = [];\n" +
                           "rl.on('line', (line) => { inputLines.push(line); });\n" +
                           "rl.on('close', () => {\n" +
                           "  const input = inputLines.join('\\n');\n" +
                           code + "\n" +
                           "});";
        
        String fileName = "solution.js";
        Files.write(Paths.get(workDir, fileName), wrappedCode.getBytes());
        
        ProcessBuilder pb = new ProcessBuilder("node", fileName);
        pb.directory(new File(workDir));
        pb.redirectErrorStream(false);
        
        Process process = pb.start();
        
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        if (!process.waitFor(timeLimit, TimeUnit.SECONDS)) {
            process.destroy();
            throw new TimeoutException("Execution timeout");
        }
        
        if (process.exitValue() != 0) {
            String error = readStream(process.getErrorStream());
            throw new Exception("Runtime error: " + error);
        }
        
        return readStream(process.getInputStream());
    }
    
    private String executeC(String code, String input, String workDir, int timeLimit) throws Exception {
        String fileName = "solution.c";
        String outputFile = "solution.out";
        Files.write(Paths.get(workDir, fileName), code.getBytes());
        
        // Compile
        Process compileProcess = new ProcessBuilder("gcc", fileName, "-o", outputFile)
            .directory(new File(workDir))
            .redirectErrorStream(true)
            .start();
        
        if (!compileProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            compileProcess.destroy();
            throw new TimeoutException("Compilation timeout");
        }
        
        if (compileProcess.exitValue() != 0) {
            String error = readStream(compileProcess.getInputStream());
            throw new Exception("Compilation error: " + error);
        }
        
        // Execute
        Process runProcess = new ProcessBuilder("./" + outputFile)
            .directory(new File(workDir))
            .redirectErrorStream(false)
            .start();
        
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = runProcess.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        if (!runProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            runProcess.destroy();
            throw new TimeoutException("Execution timeout");
        }
        
        if (runProcess.exitValue() != 0) {
            String error = readStream(runProcess.getErrorStream());
            throw new Exception("Runtime error: " + error);
        }
        
        return readStream(runProcess.getInputStream());
    }
    
    private String executeCpp(String code, String input, String workDir, int timeLimit) throws Exception {
        String fileName = "solution.cpp";
        String outputFile = "solution.out";
        Files.write(Paths.get(workDir, fileName), code.getBytes());
        
        // Compile
        Process compileProcess = new ProcessBuilder("g++", fileName, "-o", outputFile)
            .directory(new File(workDir))
            .redirectErrorStream(true)
            .start();
        
        if (!compileProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            compileProcess.destroy();
            throw new TimeoutException("Compilation timeout");
        }
        
        if (compileProcess.exitValue() != 0) {
            String error = readStream(compileProcess.getInputStream());
            throw new Exception("Compilation error: " + error);
        }
        
        // Execute
        Process runProcess = new ProcessBuilder("./" + outputFile)
            .directory(new File(workDir))
            .redirectErrorStream(false)
            .start();
        
        if (input != null && !input.isEmpty()) {
            try (OutputStream os = runProcess.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            }
        }
        
        if (!runProcess.waitFor(timeLimit, TimeUnit.SECONDS)) {
            runProcess.destroy();
            throw new TimeoutException("Execution timeout");
        }
        
        if (runProcess.exitValue() != 0) {
            String error = readStream(runProcess.getErrorStream());
            throw new Exception("Runtime error: " + error);
        }
        
        return readStream(runProcess.getInputStream());
    }
    
    private String extractJavaClassName(String code) {
        String[] lines = code.split("\\n");
        for (String line : lines) {
            if (line.contains("public class")) {
                int start = line.indexOf("class") + 6;
                int end = line.indexOf("{", start);
                if (end == -1) end = line.indexOf(" ", start);
                if (end == -1) end = line.length();
                return line.substring(start, end).trim();
            }
        }
        return null;
    }
    
    private String readStream(InputStream is) throws IOException {
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }
        return output.toString().trim();
    }
    
    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
}
