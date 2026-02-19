package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "discussions")
public class Discussion {
    @Id
    private String id;
    
    private String courseId;
    
    private String userId;
    
    private String userName;
    
    private String userProfilePic;
    
    private String title;
    
    private String content;
    
    private String moduleId;
    
    private int likes = 0;
    
    private List<String> likedBy = new ArrayList<>();  // Track user IDs who liked
    
    private int replies = 0;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt = LocalDateTime.now();
}
