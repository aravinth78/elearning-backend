package com.elearning.controller;

import com.elearning.model.Certificate;
import com.elearning.service.CertificateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/certificates")
@CrossOrigin(origins = "*")
public class CertificateController {
    
    @Autowired
    private CertificateService certificateService;
    
    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Certificate> generateCertificate(@RequestBody Map<String, String> request) {
        String userId = request.get("userId");
        String courseId = request.get("courseId");
        return ResponseEntity.ok(certificateService.generateCertificate(userId, courseId));
    }
    
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Certificate>> getUserCertificates(@PathVariable String userId) {
        return ResponseEntity.ok(certificateService.getUserCertificates(userId));
    }
    
    @GetMapping("/verify/{verificationCode}")
    public ResponseEntity<Certificate> verifyCertificate(@PathVariable String verificationCode) {
        return ResponseEntity.ok(certificateService.verifyCertificate(verificationCode));
    }
    
    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> downloadCertificate(@PathVariable String fileName) {
        try {
            File file = new File("certificates/" + fileName);
            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }
            
            Resource resource = new FileSystemResource(file);
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping("/{certificateId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Map<String, String>> revokeCertificate(@PathVariable String certificateId) {
        certificateService.revokeCertificate(certificateId);
        return ResponseEntity.ok(Map.of("message", "Certificate revoked successfully"));
    }
    
    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Certificate>> getCourseCertificates(@PathVariable String courseId) {
        return ResponseEntity.ok(certificateService.getCourseCertificates(courseId));
    }
}
