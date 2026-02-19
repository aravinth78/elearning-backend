package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "certificates")
public class Certificate {
    @Id
    private String id;
    
    private String userId;
    
    private String userName;
    
    private String courseId;
    
    private String courseName;
    
    private String certificateUrl;
    
    private String verificationCode;
    
    private LocalDateTime issuedAt = LocalDateTime.now();
    
    private String issuedBy;
    
    private String templateUrl;
}
