package com.elearning.controller;

import com.elearning.model.Wishlist;
import com.elearning.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class WishlistController {
    
    private final WishlistService wishlistService;
    
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Wishlist> getWishlist(Principal principal) {
        Wishlist wishlist = wishlistService.getUserWishlist(principal.getName());
        return ResponseEntity.ok(wishlist);
    }
    
    @PostMapping("/add")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Wishlist> addToWishlist(@RequestBody Map<String, String> request, Principal principal) {
        String courseId = request.get("courseId");
        Wishlist wishlist = wishlistService.addToWishlist(principal.getName(), courseId);
        return ResponseEntity.ok(wishlist);
    }
    
    @PostMapping("/remove")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Wishlist> removeFromWishlist(@RequestBody Map<String, String> request, Principal principal) {
        String courseId = request.get("courseId");
        Wishlist wishlist = wishlistService.removeFromWishlist(principal.getName(), courseId);
        return ResponseEntity.ok(wishlist);
    }
    
    @GetMapping("/check/{courseId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Boolean>> isInWishlist(@PathVariable String courseId, Principal principal) {
        boolean inWishlist = wishlistService.isInWishlist(principal.getName(), courseId);
        return ResponseEntity.ok(Map.of("inWishlist", inWishlist));
    }
    
    @DeleteMapping("/clear")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> clearWishlist(Principal principal) {
        wishlistService.clearWishlist(principal.getName());
        return ResponseEntity.ok().build();
    }
}
