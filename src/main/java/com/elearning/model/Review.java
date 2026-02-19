package com.elearning.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "reviews")
public class Review {
    @Id
    private String id;
    private String courseId;
    private String userId;
    private String userName;
    private int rating; // 1-5
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> helpfulVotes = new ArrayList<>(); // User IDs who found it helpful
    private List<String> unhelpfulVotes = new ArrayList<>();
    private boolean approved = true; // Admin moderation
    private String adminNote;
}
