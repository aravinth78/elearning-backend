package com.elearning.controller;

import com.elearning.model.Badge;
import com.elearning.service.BadgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/badges")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BadgeController {
    
    private final BadgeService badgeService;
    
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Badge>> getUserBadges(Principal principal) {
        List<Badge> badges = badgeService.getUserBadges(principal.getName());
        return ResponseEntity.ok(badges);
    }
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Badge>> getUserBadgesByUserId(@PathVariable String userId) {
        List<Badge> badges = badgeService.getUserBadges(userId);
        return ResponseEntity.ok(badges);
    }
    
    @GetMapping("/type/{badgeType}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Badge>> getBadgesByType(@PathVariable Badge.BadgeType badgeType) {
        List<Badge> badges = badgeService.getAllBadgesOfType(badgeType);
        return ResponseEntity.ok(badges);
    }
}
