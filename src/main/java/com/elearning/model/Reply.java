package com.elearning.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "replies")
public class Reply {
    @Id
    private String id;
    private String discussionId;
    private String userId;
    private String userName;
    private String userRole;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<String> upvotes = new ArrayList<>();
    private List<String> downvotes = new ArrayList<>();
    private boolean isAcceptedAnswer = false;
}
