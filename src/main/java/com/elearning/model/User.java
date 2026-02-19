package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String email;
    
    private String password;
    
    private String fullName;
    
    private String googleId;
    
    private String profilePicture;
    
    private Role role = Role.STUDENT;

    private AffiliationType affiliationType = AffiliationType.INDEPENDENT;

    private TeacherType teacherType = TeacherType.INDEPENDENT;

    private String collegeId;

    private String collegeDisplayName;

    private String collegeMembershipId;

    private String pendingCollegeMembershipId;
    
    private boolean enabled = true;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    private List<String> enrolledCourses = new ArrayList<>();
    
    private List<String> createdCourses = new ArrayList<>();
    
    private List<String> preferences = new ArrayList<>();
    
    private String phoneNumber;
    
    private String bio;
    
    public enum Role {
        STUDENT, TEACHER, ADMIN
    }

    public enum AffiliationType {
        INDEPENDENT, COLLEGE
    }

    public enum TeacherType {
        INDEPENDENT, COLLEGE_FACULTY
    }
}
