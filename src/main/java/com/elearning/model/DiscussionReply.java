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
@Document(collection = "discussion_replies")
public class DiscussionReply {
    @Id
    private String id;
    
    private String discussionId;
    
    private String userId;
    
    private String userName;
    
    private String userProfilePic;
    
    private String content;
    
    private int likes = 0;
    
    private List<String> likedBy = new ArrayList<>();  // Track user IDs who liked
    
    private boolean isAcceptedAnswer = false;
    
    private LocalDateTime createdAt = LocalDateTime.now();
}
