package com.elearning.controller;

import com.elearning.model.Course;
import com.elearning.model.Course.CourseVisibility;
import com.elearning.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Public API endpoints that don't require authentication.
 * Used for landing page and public information.
 */
@RestController
@RequestMapping("/api/public")
@CrossOrigin(origins = "*")
public class PublicController {

    @Autowired
    private CourseService courseService;

    /**
     * Get public courses for the landing page.
     * Returns published courses that are marked as GLOBAL visibility.
     */
    @GetMapping("/courses")
    public ResponseEntity<List<Map<String, Object>>> getPublicCourses() {
        List<Course> publishedCourses = courseService.getPublishedCourses();
        
        // Filter to only GLOBAL visibility courses and map to safe public data
        List<Map<String, Object>> publicCourses = publishedCourses.stream()
            .filter(course -> CourseVisibility.GLOBAL.equals(course.getVisibility()))
            .limit(12) // Limit for landing page
            .map(this::mapToPublicCourseData)
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(publicCourses);
    }

    /**
     * Get featured courses (top rated or most enrolled).
     */
    @GetMapping("/courses/featured")
    public ResponseEntity<List<Map<String, Object>>> getFeaturedCourses() {
        List<Course> publishedCourses = courseService.getPublishedCourses();
        
        // Get global courses, sort by some criteria, limit to 6
        List<Map<String, Object>> featuredCourses = publishedCourses.stream()
            .filter(course -> CourseVisibility.GLOBAL.equals(course.getVisibility()))
            .limit(6)
            .map(this::mapToPublicCourseData)
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(featuredCourses);
    }

    /**
     * Get platform statistics for the landing page.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getPlatformStats() {
        List<Course> allCourses = courseService.getPublishedCourses();
        long publicCourseCount = allCourses.stream()
            .filter(course -> CourseVisibility.GLOBAL.equals(course.getVisibility()))
            .count();
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCourses", publicCourseCount);
        stats.put("totalStudents", "1000+"); // Placeholder - can be made dynamic
        stats.put("totalInstructors", "50+"); // Placeholder
        stats.put("satisfaction", "98%"); // Placeholder
        
        return ResponseEntity.ok(stats);
    }

    /**
     * Map course to public-safe data (hide sensitive information).
     */
    private Map<String, Object> mapToPublicCourseData(Course course) {
        Map<String, Object> publicData = new HashMap<>();
        publicData.put("id", course.getId());
        publicData.put("title", course.getTitle());
        publicData.put("description", course.getDescription());
        publicData.put("category", course.getCategory());
        publicData.put("thumbnail", course.getThumbnailUrl());
        publicData.put("bannerImage", course.getBannerImageUrl());
        publicData.put("creatorName", course.getCreatorName());
        publicData.put("level", course.getLevel());
        publicData.put("language", course.getLanguage());
        publicData.put("averageRating", course.getAverageRating());
        publicData.put("totalStudents", course.getTotalStudents());
        publicData.put("moduleCount", course.getModules() != null ? course.getModules().size() : 0);
        publicData.put("tags", course.getTags());
        return publicData;
    }
}
