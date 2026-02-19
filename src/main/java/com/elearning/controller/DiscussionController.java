package com.elearning.controller;

import com.elearning.model.Discussion;
import com.elearning.model.DiscussionReply;
import com.elearning.service.DiscussionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/discussions")
@CrossOrigin(origins = "*")
public class DiscussionController {
    
    @Autowired
    private DiscussionService discussionService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Discussion> createDiscussion(@RequestBody Discussion discussion) {
        return ResponseEntity.ok(discussionService.createDiscussion(discussion));
    }
    
    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Discussion>> getCourseDiscussions(@PathVariable String courseId) {
        return ResponseEntity.ok(discussionService.getCourseDiscussions(courseId));
    }
    
    @GetMapping("/course/{courseId}/module/{moduleId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Discussion>> getModuleDiscussions(@PathVariable String courseId, @PathVariable String moduleId) {
        return ResponseEntity.ok(discussionService.getModuleDiscussions(courseId, moduleId));
    }
    
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Discussion> getDiscussionById(@PathVariable String id) {
        return ResponseEntity.ok(discussionService.getDiscussionById(id));
    }
    
    @PostMapping("/replies")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<DiscussionReply> addReply(@RequestBody DiscussionReply reply) {
        return ResponseEntity.ok(discussionService.addReply(reply));
    }
    
    @GetMapping("/{discussionId}/replies")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<DiscussionReply>> getDiscussionReplies(@PathVariable String discussionId) {
        return ResponseEntity.ok(discussionService.getDiscussionReplies(discussionId));
    }
    
    @PostMapping("/{discussionId}/like")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<?> likeDiscussion(@PathVariable String discussionId, @RequestParam String userId) {
        Map<String, Object> result = discussionService.toggleLikeDiscussion(discussionId, userId);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/replies/{replyId}/like")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<?> likeReply(@PathVariable String replyId, @RequestParam String userId) {
        Map<String, Object> result = discussionService.toggleLikeReply(replyId, userId);
        return ResponseEntity.ok(result);
    }
}
