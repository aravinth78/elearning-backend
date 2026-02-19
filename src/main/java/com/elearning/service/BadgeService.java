package com.elearning.service;

import com.elearning.model.Badge;
import com.elearning.repository.BadgeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BadgeService {
    
    private final BadgeRepository badgeRepository;
    
    public Badge awardBadge(String userId, Badge.BadgeType badgeType, String metadata) {
        // Check if user already has this badge
        if (badgeRepository.existsByUserIdAndType(userId, badgeType)) {
            return null; // Badge already awarded
        }
        
        Badge badge = new Badge();
        badge.setUserId(userId);
        badge.setType(badgeType);
        badge.setTitle(getBadgeTitle(badgeType));
        badge.setDescription(getBadgeDescription(badgeType));
        badge.setIconUrl(getBadgeIconUrl(badgeType));
        badge.setEarnedAt(LocalDateTime.now());
        badge.setMetadata(metadata);
        
        return badgeRepository.save(badge);
    }
    
    public List<Badge> getUserBadges(String userId) {
        return badgeRepository.findByUserId(userId);
    }
    
    public List<Badge> getAllBadgesOfType(Badge.BadgeType badgeType) {
        return badgeRepository.findByType(badgeType);
    }
    
    public boolean hasBadge(String userId, Badge.BadgeType badgeType) {
        return badgeRepository.existsByUserIdAndType(userId, badgeType);
    }
    
    private String getBadgeTitle(Badge.BadgeType badgeType) {
        return switch (badgeType) {
            case COURSE_COMPLETED -> "Course Completed";
            case FIRST_COURSE -> "First Steps";
            case FIVE_COURSES -> "Learning Enthusiast";
            case TEN_COURSES -> "Knowledge Seeker";
            case PERFECT_QUIZ -> "Perfect Score";
            case STREAK_7_DAYS -> "Week Warrior";
            case STREAK_30_DAYS -> "Monthly Master";
            case EARLY_BIRD -> "Early Bird";
            case HELPFUL_REVIEWER -> "Helpful Reviewer";
            case TOP_CONTRIBUTOR -> "Top Contributor";
        };
    }
    
    private String getBadgeDescription(Badge.BadgeType badgeType) {
        return switch (badgeType) {
            case COURSE_COMPLETED -> "Completed a course successfully";
            case FIRST_COURSE -> "Completed your first course";
            case FIVE_COURSES -> "Completed 5 courses";
            case TEN_COURSES -> "Completed 10 courses";
            case PERFECT_QUIZ -> "Scored 100% on a quiz";
            case STREAK_7_DAYS -> "7-day learning streak";
            case STREAK_30_DAYS -> "30-day learning streak";
            case EARLY_BIRD -> "Enrolled in a course within first week of launch";
            case HELPFUL_REVIEWER -> "Your reviews helped 50+ learners";
            case TOP_CONTRIBUTOR -> "Made 100+ discussion contributions";
        };
    }
    
    private String getBadgeIconUrl(Badge.BadgeType badgeType) {
        // Return placeholder URLs - these should be replaced with actual icon URLs
        return "/badges/" + badgeType.name().toLowerCase() + ".png";
    }
    
    // Helper methods for automatic badge awarding
    public void checkAndAwardCourseCompletionBadges(String userId, int completedCoursesCount) {
        if (completedCoursesCount == 1) {
            awardBadge(userId, Badge.BadgeType.FIRST_COURSE, null);
        } else if (completedCoursesCount == 5) {
            awardBadge(userId, Badge.BadgeType.FIVE_COURSES, null);
        } else if (completedCoursesCount == 10) {
            awardBadge(userId, Badge.BadgeType.TEN_COURSES, null);
        }
    }
}
