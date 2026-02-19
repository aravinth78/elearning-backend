package com.elearning.controller;

import com.elearning.dto.QuizRequest;
import com.elearning.model.Course;
import com.elearning.model.Module;
import com.elearning.service.CourseService;
import com.elearning.service.ExcelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "*")
public class CourseController {
    
    @Autowired
    private CourseService courseService;
    
    @Autowired
    private ExcelService excelService;
    
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> createCourse(@RequestBody Course course) {
        return ResponseEntity.ok(courseService.createCourse(course));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Course> getCourseById(@PathVariable String id) {
        Course course = courseService.getCourseById(id);
        System.out.println("=== GET COURSE BY ID ===");
        System.out.println("Course ID: " + course.getId());
        System.out.println("Course Title: " + course.getTitle());
        System.out.println("Visibility: " + course.getVisibility());
        System.out.println("Target College IDs: " + course.getTargetCollegeIds());
        System.out.println("Is Published: " + course.isPublished());
        System.out.println("======================");
        return ResponseEntity.ok(course);
    }
    
    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {
        return ResponseEntity.ok(courseService.getAllCourses());
    }
    
    @GetMapping("/published")
    public ResponseEntity<List<Course>> getPublishedCourses() {
        return ResponseEntity.ok(courseService.getPublishedCourses());
    }
    
    @GetMapping("/creator/{creatorId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<Course>> getCoursesByCreator(@PathVariable String creatorId) {
        return ResponseEntity.ok(courseService.getCoursesByCreator(creatorId));
    }
    
    @GetMapping("/search")
    public ResponseEntity<List<Course>> searchCourses(@RequestParam String query) {
        return ResponseEntity.ok(courseService.searchCourses(query));
    }

    @GetMapping("/search/user")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Course>> searchCoursesForUser(
            @RequestParam String query, 
            @RequestParam String userId) {
        return ResponseEntity.ok(courseService.searchCoursesForUser(query, userId));
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Course>> getAvailableCourses(@RequestParam String userId) {
        return ResponseEntity.ok(courseService.getAvailableCoursesForUser(userId));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> updateCourse(@PathVariable String id, @RequestBody Course course) {
        return ResponseEntity.ok(courseService.updateCourse(id, course));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteCourse(@PathVariable String id) {
        courseService.deleteCourse(id);
        return ResponseEntity.ok(Map.of("message", "Course deleted successfully"));
    }
    
    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> publishCourse(@PathVariable String id) {
        return ResponseEntity.ok(courseService.publishCourse(id));
    }
    
    @PostMapping("/{courseId}/modules")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> addModule(@PathVariable String courseId, @RequestBody Module module) {
        return ResponseEntity.ok(courseService.addModule(courseId, module));
    }
    
    @PutMapping("/{courseId}/modules/{moduleId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> updateModule(@PathVariable String courseId, @PathVariable String moduleId, @RequestBody Module module) {
        return ResponseEntity.ok(courseService.updateModule(courseId, moduleId, module));
    }
    
    @DeleteMapping("/{courseId}/modules/{moduleId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteModule(@PathVariable String courseId, @PathVariable String moduleId) {
        courseService.deleteModule(courseId, moduleId);
        return ResponseEntity.ok(Map.of("message", "Module deleted successfully"));
    }
    
    @PostMapping("/{courseId}/refresh")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Course> refreshCourseData(@PathVariable String courseId) {
        return ResponseEntity.ok(courseService.refreshCourseData(courseId));
    }
    
    @PostMapping("/{courseId}/invite-students")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> inviteStudents(
            @PathVariable String courseId,
            @RequestParam("file") MultipartFile file) {
        try {
            Course course = courseService.getCourseById(courseId);
            List<Map<String, String>> students = excelService.processStudentExcel(file, courseId, course.getTitle());
            return ResponseEntity.ok(Map.of(
                    "message", "Invitations sent successfully",
                    "count", students.size(),
                    "students", students
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/{courseId}/upload-banner")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> uploadBannerImage(
            @PathVariable String courseId,
            @RequestParam("banner") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please select a file"));
            }
            
            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Only image files are allowed"));
            }
            
            // Create uploads directory if it doesn't exist
            String uploadDir = "uploads/banners/";
            File uploadDirectory = new File(uploadDir);
            if (!uploadDirectory.exists()) {
                uploadDirectory.mkdirs();
            }
            
            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename != null ? 
                originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";
            String fileName = courseId + "_" + UUID.randomUUID().toString() + fileExtension;
            
            // Save file
            Path filePath = Paths.get(uploadDir + fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Update course with banner URL
            String bannerUrl = "/uploads/banners/" + fileName;
            Course course = courseService.getCourseById(courseId);
            course.setBannerImageUrl(bannerUrl);
            courseService.updateCourse(courseId, course);
            
            return ResponseEntity.ok(Map.of(
                "message", "Banner uploaded successfully",
                "bannerUrl", bannerUrl
            ));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to upload file: " + e.getMessage()));
        }
    }
    
    @PostMapping("/{courseId}/upload-thumbnail")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> uploadThumbnailImage(
            @PathVariable String courseId,
            @RequestParam("thumbnail") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please select a file"));
            }
            
            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Only image files are allowed"));
            }
            
            // Create uploads directory if it doesn't exist
            String uploadDir = "uploads/thumbnails/";
            File uploadDirectory = new File(uploadDir);
            if (!uploadDirectory.exists()) {
                uploadDirectory.mkdirs();
            }
            
            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String fileExtension = originalFilename != null ? 
                originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";
            String fileName = courseId + "_" + UUID.randomUUID().toString() + fileExtension;
            
            // Save file
            Path filePath = Paths.get(uploadDir + fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Update course with thumbnail URL
            String thumbnailUrl = "/uploads/thumbnails/" + fileName;
            Course course = courseService.getCourseById(courseId);
            course.setThumbnailUrl(thumbnailUrl);
            courseService.updateCourse(courseId, course);
            
            return ResponseEntity.ok(Map.of(
                "message", "Thumbnail uploaded successfully",
                "thumbnailUrl", thumbnailUrl
            ));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to upload file: " + e.getMessage()));
        }
    }
    
    @PostMapping("/{courseId}/upload-document")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> uploadCourseDocument(
            @PathVariable String courseId,
            @RequestParam("document") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("uploadedBy") String uploadedBy) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please select a file"));
            }
            
            // Validate file type - allow common document formats
            String contentType = file.getContentType();
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid filename"));
            }
            
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            List<String> allowedExtensions = List.of(".pdf", ".doc", ".docx", ".ppt", ".pptx", ".xls", ".xlsx", ".txt");
            
            if (!allowedExtensions.contains(fileExtension)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Only document files are allowed (PDF, DOC, DOCX, PPT, PPTX, XLS, XLSX, TXT)"));
            }
            
            // Create uploads directory if it doesn't exist
            String uploadDir = "uploads/documents/";
            File uploadDirectory = new File(uploadDir);
            if (!uploadDirectory.exists()) {
                uploadDirectory.mkdirs();
            }
            
            // Generate unique filename
            String fileName = courseId + "_" + UUID.randomUUID().toString() + fileExtension;
            
            // Save file
            Path filePath = Paths.get(uploadDir + fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Create document object
            String documentUrl = "/uploads/documents/" + fileName;
            String fileType = fileExtension.substring(1); // Remove the dot
            Course.CourseDocument document = new Course.CourseDocument(
                title,
                originalFilename,
                documentUrl,
                fileType,
                file.getSize(),
                uploadedBy
            );
            
            // Add document to course
            Course course = courseService.getCourseById(courseId);
            course.getCourseDocuments().add(document);
            courseService.updateCourse(courseId, course);
            
            return ResponseEntity.ok(Map.of(
                "message", "Document uploaded successfully",
                "document", document
            ));
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to upload file: " + e.getMessage()));
        }
    }
    
    @DeleteMapping("/{courseId}/documents/{documentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteCourseDocument(
            @PathVariable String courseId,
            @PathVariable String documentId) {
        try {
            Course course = courseService.getCourseById(courseId);
            
            // Find and remove document
            Course.CourseDocument documentToDelete = course.getCourseDocuments().stream()
                .filter(doc -> doc.getId().equals(documentId))
                .findFirst()
                .orElse(null);
            
            if (documentToDelete == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Document not found"));
            }
            
            // Delete file from filesystem
            String filePath = documentToDelete.getFileUrl().replace("/uploads/documents/", "uploads/documents/");
            File file = new File(filePath);
            if (file.exists()) {
                file.delete();
            }
            
            // Remove from course
            course.getCourseDocuments().removeIf(doc -> doc.getId().equals(documentId));
            courseService.updateCourse(courseId, course);
            
            return ResponseEntity.ok(Map.of("message", "Document deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to delete document: " + e.getMessage()));
        }
    }
    
    @GetMapping("/{courseId}/documents")
    public ResponseEntity<?> getCourseDocuments(@PathVariable String courseId) {
        try {
            Course course = courseService.getCourseById(courseId);
            return ResponseEntity.ok(course.getCourseDocuments());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to fetch documents: " + e.getMessage()));
        }
    }
    
    // ==================== QUIZ MANAGEMENT ENDPOINTS ====================
    
    /**
     * Add a new quiz to a specific module
     */
    @PostMapping("/{courseId}/modules/{moduleId}/quizzes")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> addQuizToModule(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @RequestBody QuizRequest quizRequest) {
        try {
            Module.Quiz quiz = courseService.addQuizToModule(courseId, moduleId, quizRequest);
            return ResponseEntity.ok(Map.of(
                "message", "Quiz added successfully",
                "quiz", quiz
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Update an existing quiz in a module
     */
    @PutMapping("/{courseId}/modules/{moduleId}/quizzes/{quizId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> updateQuiz(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String quizId,
            @RequestBody QuizRequest quizRequest) {
        try {
            Module.Quiz quiz = courseService.updateQuiz(courseId, moduleId, quizId, quizRequest);
            return ResponseEntity.ok(Map.of(
                "message", "Quiz updated successfully",
                "quiz", quiz
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Delete a quiz from a module
     */
    @DeleteMapping("/{courseId}/modules/{moduleId}/quizzes/{quizId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteQuiz(
            @PathVariable String courseId,
            @PathVariable String moduleId,
            @PathVariable String quizId) {
        try {
            courseService.deleteQuiz(courseId, moduleId, quizId);
            return ResponseEntity.ok(Map.of("message", "Quiz deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get all quizzes for a specific module
     */
    @GetMapping("/{courseId}/modules/{moduleId}/quizzes")
    public ResponseEntity<?> getModuleQuizzes(
            @PathVariable String courseId,
            @PathVariable String moduleId) {
        try {
            List<Module.Quiz> quizzes = courseService.getModuleQuizzes(courseId, moduleId);
            return ResponseEntity.ok(quizzes);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Auto-generate quizzes for a module using AI
     */
    @PostMapping("/{courseId}/modules/{moduleId}/quizzes/generate")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> generateQuizzesForModule(
            @PathVariable String courseId,
            @PathVariable String moduleId) {
        try {
            List<Module.Quiz> quizzes = courseService.generateQuizzesForModule(courseId, moduleId);
            return ResponseEntity.ok(Map.of(
                "message", "Quizzes generated successfully",
                "quizzes", quizzes,
                "count", quizzes.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
