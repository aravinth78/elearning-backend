package com.elearning.service;

import com.elearning.model.Discussion;
import com.elearning.model.DiscussionReply;
import com.elearning.model.Notification;
import com.elearning.model.Badge;
import com.elearning.repository.DiscussionReplyRepository;
import com.elearning.repository.DiscussionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DiscussionService {
    
    @Autowired
    private DiscussionRepository discussionRepository;
    
    @Autowired
    private DiscussionReplyRepository replyRepository;
    
    @Autowired
    private NotificationService notificationService;

    @Autowired
    private BadgeService badgeService;
    
    public Discussion createDiscussion(Discussion discussion) {
        discussion.setCreatedAt(LocalDateTime.now());
        discussion.setUpdatedAt(LocalDateTime.now());
        Discussion savedDiscussion = discussionRepository.save(discussion);
        
        // Check if user should get TOP_CONTRIBUTOR badge (100+ discussions + replies)
        checkAndAwardTopContributorBadge(discussion.getUserId());
        
        return savedDiscussion;
    }
    
    public List<Discussion> getCourseDiscussions(String courseId) {
        return discussionRepository.findByCourseId(courseId);
    }
    
    public List<Discussion> getModuleDiscussions(String courseId, String moduleId) {
        return discussionRepository.findByCourseIdAndModuleId(courseId, moduleId);
    }
    
    public Discussion getDiscussionById(String id) {
        return discussionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Discussion not found"));
    }
    
    public DiscussionReply addReply(DiscussionReply reply) {
        reply.setCreatedAt(LocalDateTime.now());
        DiscussionReply savedReply = replyRepository.save(reply);
        
        Discussion discussion = getDiscussionById(reply.getDiscussionId());
        discussion.setReplies(discussion.getReplies() + 1);
        discussionRepository.save(discussion);
        
        // Check if user should get TOP_CONTRIBUTOR badge (100+ discussions + replies)
        checkAndAwardTopContributorBadge(reply.getUserId());
        
        // Notify discussion author if replier is different
        if (discussion.getUserId() != null && !discussion.getUserId().equals(reply.getUserId())) {
            notificationService.createNotification(
                discussion.getUserId(),
                Notification.NotificationType.DISCUSSION_REPLY,
                "💬 New Reply to Your Discussion",
                reply.getUserName() + " replied to your discussion: \"" + discussion.getTitle() + "\"",
                discussion.getId(),
                "DISCUSSION"
            );
        }
        
        // Notify other participants (previous repliers) except the current replier and discussion author
        List<DiscussionReply> existingReplies = replyRepository.findByDiscussionId(reply.getDiscussionId());
        java.util.Set<String> notifiedUsers = new java.util.HashSet<>();
        notifiedUsers.add(reply.getUserId()); // Don't notify the replier
        notifiedUsers.add(discussion.getUserId()); // Don't notify author twice
        
        for (DiscussionReply existingReply : existingReplies) {
            String participantId = existingReply.getUserId();
            if (participantId != null && !notifiedUsers.contains(participantId)) {
                notificationService.createNotification(
                    participantId,
                    Notification.NotificationType.DISCUSSION_REPLY,
                    "💬 New Reply in Discussion",
                    reply.getUserName() + " also replied to the discussion: \"" + discussion.getTitle() + "\"",
                    discussion.getId(),
                    "DISCUSSION"
                );
                notifiedUsers.add(participantId);
            }
        }
        
        return savedReply;
    }
    
    public List<DiscussionReply> getDiscussionReplies(String discussionId) {
        return replyRepository.findByDiscussionId(discussionId);
    }
    
    public void likeDiscussion(String discussionId) {
        Discussion discussion = getDiscussionById(discussionId);
        discussion.setLikes(discussion.getLikes() + 1);
        discussionRepository.save(discussion);
    }
    
    public Map<String, Object> toggleLikeDiscussion(String discussionId, String userId) {
        Discussion discussion = getDiscussionById(discussionId);
        Map<String, Object> result = new HashMap<>();
        
        if (discussion.getLikedBy() == null) {
            discussion.setLikedBy(new java.util.ArrayList<>());
        }
        
        if (discussion.getLikedBy().contains(userId)) {
            // Unlike - remove user from likedBy list
            discussion.getLikedBy().remove(userId);
            discussion.setLikes(Math.max(0, discussion.getLikes() - 1));
            result.put("action", "unliked");
        } else {
            // Like - add user to likedBy list
            discussion.getLikedBy().add(userId);
            discussion.setLikes(discussion.getLikes() + 1);
            result.put("action", "liked");
        }
        
        discussionRepository.save(discussion);
        result.put("likes", discussion.getLikes());
        result.put("likedBy", discussion.getLikedBy());
        return result;
    }
    
    public void likeReply(String replyId) {
        DiscussionReply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new RuntimeException("Reply not found"));
        reply.setLikes(reply.getLikes() + 1);
        replyRepository.save(reply);
    }
    
    public Map<String, Object> toggleLikeReply(String replyId, String userId) {
        DiscussionReply reply = replyRepository.findById(replyId)
                .orElseThrow(() -> new RuntimeException("Reply not found"));
        Map<String, Object> result = new HashMap<>();
        
        if (reply.getLikedBy() == null) {
            reply.setLikedBy(new java.util.ArrayList<>());
        }
        
        if (reply.getLikedBy().contains(userId)) {
            // Unlike - remove user from likedBy list
            reply.getLikedBy().remove(userId);
            reply.setLikes(Math.max(0, reply.getLikes() - 1));
            result.put("action", "unliked");
        } else {
            // Like - add user to likedBy list
            reply.getLikedBy().add(userId);
            reply.setLikes(reply.getLikes() + 1);
            result.put("action", "liked");
        }
        
        replyRepository.save(reply);
        result.put("likes", reply.getLikes());
        result.put("likedBy", reply.getLikedBy());
        return result;
    }
    
    private void checkAndAwardTopContributorBadge(String userId) {
        // Count total discussions and replies by user
        long discussionCount = discussionRepository.countByUserId(userId);
        long replyCount = replyRepository.countByUserId(userId);
        long totalContributions = discussionCount + replyCount;
        
        if (totalContributions >= 100) {
            badgeService.awardBadge(userId, Badge.BadgeType.TOP_CONTRIBUTOR, null);
        }
    }
}
