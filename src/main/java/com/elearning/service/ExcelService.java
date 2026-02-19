package com.elearning.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExcelService {
    
    @Autowired
    private EmailService emailService;
    
    @Value("${app.frontend.url}")
    private String frontendUrl;
    
    public List<Map<String, String>> processStudentExcel(MultipartFile file, String courseId, String courseName) {
        List<Map<String, String>> students = new ArrayList<>();
        
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Map<String, String> student = new HashMap<>();
                    
                    String name = row.getCell(0) != null ? row.getCell(0).getStringCellValue() : "";
                    String email = row.getCell(1) != null ? row.getCell(1).getStringCellValue() : "";
                    
                    if (!email.isEmpty()) {
                        student.put("name", name);
                        student.put("email", email);
                        students.add(student);
                        
                        String enrollmentLink = frontendUrl + "/courses/" + courseId + "/enroll";
                        emailService.sendCourseInvite(email, name, courseName, enrollmentLink);
                    }
                }
            }
            
        } catch (IOException e) {
            throw new RuntimeException("Error processing Excel file: " + e.getMessage());
        }
        
        return students;
    }
}
