package com.elearning.controller;

import com.elearning.dto.CollegeMembershipRequest;
import com.elearning.dto.MembershipDecisionRequest;
import com.elearning.model.College;
import com.elearning.model.CollegeMembership;
import com.elearning.model.CollegeMembership.MembershipRole;
import com.elearning.model.CollegeMembership.MembershipStatus;
import com.elearning.service.CollegeMembershipService;
import com.elearning.service.CollegeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/colleges")
@CrossOrigin(origins = "*")
public class CollegeController {

    @Autowired
    private CollegeService collegeService;

    @Autowired
    private CollegeMembershipService collegeMembershipService;

    @GetMapping("/search")
    public ResponseEntity<List<College>> searchColleges(@RequestParam(required = false) String query) {
        return ResponseEntity.ok(collegeService.searchColleges(query));
    }
    
    @GetMapping("/by-state")
    public ResponseEntity<List<College>> getCollegesByState(@RequestParam String state) {
        return ResponseEntity.ok(collegeService.searchColleges(state));
    }

    @GetMapping
    public ResponseEntity<List<College>> getAllColleges() {
        return ResponseEntity.ok(collegeService.getAllColleges());
    }

    @GetMapping("/{id}")
    public ResponseEntity<College> getCollegeById(@PathVariable String id) {
        return ResponseEntity.ok(collegeService.getCollegeById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<College> saveCollege(@RequestBody College college) {
        return ResponseEntity.ok(collegeService.saveCollege(college));
    }

    @PostMapping("/{collegeId}/memberships")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<CollegeMembership> requestMembership(@PathVariable String collegeId,
                                                               @RequestBody CollegeMembershipRequest request) {
        validateMembershipRequest(request);
        CollegeMembership membership = collegeMembershipService.requestMembership(
                request.getUserId(),
                collegeId,
                request.getRole(),
                request.getDepartment(),
                request.getYear(),
                request.getRollNumber()
        );
        return ResponseEntity.ok(membership);
    }

    @PostMapping("/{collegeId}/memberships/{membershipId}/approve")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<CollegeMembership> approveMembership(@PathVariable String collegeId,
                                                               @PathVariable String membershipId,
                                                               @RequestBody MembershipDecisionRequest request) {
        validateDecisionRequest(request);
        return ResponseEntity.ok(collegeMembershipService.approveMembership(membershipId, request.getApproverId()));
    }

    @PostMapping("/{collegeId}/memberships/{membershipId}/reject")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<CollegeMembership> rejectMembership(@PathVariable String collegeId,
                                                              @PathVariable String membershipId,
                                                              @RequestBody MembershipDecisionRequest request) {
        validateDecisionRequest(request);
        return ResponseEntity.ok(collegeMembershipService.rejectMembership(membershipId, request.getApproverId(), request.getReason()));
    }

    @GetMapping("/{collegeId}/memberships")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<List<CollegeMembership>> listMemberships(@PathVariable String collegeId,
                                                                   @RequestParam(required = false) String status,
                                                                   @RequestParam(required = false) String role) {
        MembershipStatus membershipStatus = parseStatus(status);
        MembershipRole membershipRole = parseRole(role);
        return ResponseEntity.ok(collegeMembershipService.getMembershipsByCollege(collegeId, membershipStatus, membershipRole));
    }

    @GetMapping("/memberships/user/{userId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<CollegeMembership>> getUserMemberships(@PathVariable String userId) {
        return ResponseEntity.ok(collegeMembershipService.getMembershipsForUser(userId));
    }

    @GetMapping("/memberships/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CollegeMembership>> getAllPendingMemberships(@RequestParam(required = false) String role) {
        MembershipRole membershipRole = parseRole(role);
        return ResponseEntity.ok(collegeMembershipService.getAllPendingMemberships(membershipRole));
    }

    private void validateMembershipRequest(CollegeMembershipRequest request) {
        if (request.getUserId() == null || request.getUserId().isBlank()) {
            throw new RuntimeException("userId is required");
        }
    }

    private void validateDecisionRequest(MembershipDecisionRequest request) {
        if (request.getApproverId() == null || request.getApproverId().isBlank()) {
            throw new RuntimeException("approverId is required");
        }
    }

    private MembershipStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return MembershipStatus.valueOf(value.toUpperCase());
    }

    private MembershipRole parseRole(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return MembershipRole.valueOf(value.toUpperCase());
    }
}
