package com.elearning.service;

import com.elearning.model.Wishlist;
import com.elearning.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class WishlistService {
    
    private final WishlistRepository wishlistRepository;
    
    public Wishlist getOrCreateWishlist(String userId) {
        return wishlistRepository.findByUserId(userId)
            .orElseGet(() -> {
                Wishlist wishlist = new Wishlist();
                wishlist.setUserId(userId);
                wishlist.setCourseIds(new ArrayList<>());
                wishlist.setUpdatedAt(LocalDateTime.now());
                return wishlistRepository.save(wishlist);
            });
    }
    
    public Wishlist addToWishlist(String userId, String courseId) {
        Wishlist wishlist = getOrCreateWishlist(userId);
        
        if (!wishlist.getCourseIds().contains(courseId)) {
            wishlist.getCourseIds().add(courseId);
            wishlist.setUpdatedAt(LocalDateTime.now());
            return wishlistRepository.save(wishlist);
        }
        
        return wishlist;
    }
    
    public Wishlist removeFromWishlist(String userId, String courseId) {
        Wishlist wishlist = getOrCreateWishlist(userId);
        
        wishlist.getCourseIds().remove(courseId);
        wishlist.setUpdatedAt(LocalDateTime.now());
        
        return wishlistRepository.save(wishlist);
    }
    
    public Wishlist getUserWishlist(String userId) {
        return getOrCreateWishlist(userId);
    }
    
    public boolean isInWishlist(String userId, String courseId) {
        Wishlist wishlist = wishlistRepository.findByUserId(userId).orElse(null);
        return wishlist != null && wishlist.getCourseIds().contains(courseId);
    }
    
    public void clearWishlist(String userId) {
        Wishlist wishlist = getOrCreateWishlist(userId);
        wishlist.getCourseIds().clear();
        wishlist.setUpdatedAt(LocalDateTime.now());
        wishlistRepository.save(wishlist);
    }
}
