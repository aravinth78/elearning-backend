package com.elearning.controller;

import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.service.NotificationService;
import com.elearning.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private UserService userService;
    
    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Notification>> getMyNotifications(Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        List<Notification> notifications = notificationService.getUserNotifications(user.getId());
        System.out.println("📬 Fetching notifications for user: " + user.getId() + " (" + email + ")");
        System.out.println("Total notifications found: " + notifications.size());
        return ResponseEntity.ok(notifications);
    }
    
    @GetMapping("/unread")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Notification>> getUnreadNotifications(Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        List<Notification> notifications = notificationService.getUnreadNotifications(user.getId());
        System.out.println("📬 Fetching unread notifications for user: " + user.getId() + " (" + email + ")");
        System.out.println("Unread notifications found: " + notifications.size());
        return ResponseEntity.ok(notifications);
    }
    
    @GetMapping("/unread/count")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        long count = notificationService.getUnreadCount(user.getId());
        System.out.println("📊 Unread count for user " + user.getId() + " (" + email + "): " + count);
        Map<String, Long> response = new HashMap<>();
        response.put("count", count);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Notification> markAsRead(@PathVariable String id) {
        Notification notification = notificationService.markAsRead(id);
        return ResponseEntity.ok(notification);
    }
    
    @PutMapping("/mark-all-read")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Void> markAllAsRead(Authentication authentication) {
        String email = authentication.getName();
        User user = userService.getUserByEmail(email);
        notificationService.markAllAsRead(user.getId());
        System.out.println("✅ Marked all notifications as read for user: " + user.getId());
        return ResponseEntity.ok().build();
    }
}
