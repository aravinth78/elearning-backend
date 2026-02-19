package com.elearning.controller;

import com.elearning.model.College;
import com.elearning.service.CollegeDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/colleges")
@CrossOrigin(origins = "*")
public class CollegeDataController {

    @Autowired
    private CollegeDataService collegeDataService;

    @PostMapping("/seed")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<College>> seedColleges() {
        List<College> colleges = collegeDataService.seedDefaultColleges();
        return ResponseEntity.ok(colleges);
    }

    @PostMapping("/fetch-from-api")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<College>> fetchFromUniversityAPI(
            @RequestParam(defaultValue = "India") String query,
            @RequestParam(defaultValue = "50") int count) {
        List<College> colleges = collegeDataService.fetchAndSaveColleges(query, count);
        return ResponseEntity.ok(colleges);
    }

    @PostMapping("/import-csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<College>> importFromCsv(@RequestParam(defaultValue = "data/colleges.csv") String resourcePath) {
        List<College> colleges = collegeDataService.importCollegesFromCsv(resourcePath);
        return ResponseEntity.ok(colleges);
    }

    @PostMapping("/seed-public")
    public ResponseEntity<List<College>> seedCollegesPublic() {
        List<College> colleges = collegeDataService.seedDefaultColleges();
        return ResponseEntity.ok(colleges);
    }
}
