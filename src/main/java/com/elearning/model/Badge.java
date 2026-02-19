package com.elearning.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "badges")
public class Badge {
    @Id
    private String id;
    private String userId;
    private BadgeType type;
    private String title;
    private String description;
    private String iconUrl;
    private LocalDateTime earnedAt;
    private String metadata; // JSON string for additional data
    
    public enum BadgeType {
        COURSE_COMPLETED,
        FIRST_COURSE,
        FIVE_COURSES,
        TEN_COURSES,
        PERFECT_QUIZ,
        STREAK_7_DAYS,
        STREAK_30_DAYS,
        EARLY_BIRD,
        HELPFUL_REVIEWER,
        TOP_CONTRIBUTOR
    }
}
