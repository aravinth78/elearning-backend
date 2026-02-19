package com.elearning.service;

import com.elearning.model.College;
import com.elearning.model.College.CollegeStatus;
import com.elearning.model.CollegeMembership.MembershipRole;
import com.elearning.repository.CollegeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CollegeService {

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private CollegeDataService collegeDataService;

    public College getCollegeById(String collegeId) {
        return collegeRepository.findById(collegeId)
                .orElseThrow(() -> new RuntimeException("College not found"));
    }

    public List<College> getAllColleges() {
        return collegeRepository.findByStatus(CollegeStatus.ACTIVE);
    }

    public List<College> searchColleges(String query) {
        return collegeDataService.searchColleges(query);
    }

    public College saveCollege(College college) {
        if (college.getStatus() == null) {
            college.setStatus(CollegeStatus.ACTIVE);
        }
        college.setUpdatedAt(LocalDateTime.now());
        if (college.getId() == null) {
            college.setCreatedAt(LocalDateTime.now());
        }
        return collegeRepository.save(college);
    }

    public void addApprovedMember(String collegeId, String userId, MembershipRole role) {
        College college = getCollegeById(collegeId);
        if (role == MembershipRole.TEACHER && !college.getTeacherIds().contains(userId)) {
            college.getTeacherIds().add(userId);
        }
        if (role == MembershipRole.STUDENT && !college.getStudentIds().contains(userId)) {
            college.getStudentIds().add(userId);
        }
        college.setUpdatedAt(LocalDateTime.now());
        collegeRepository.save(college);
    }

    public void removeMember(String collegeId, String userId, MembershipRole role) {
        College college = getCollegeById(collegeId);
        if (role == MembershipRole.TEACHER) {
            college.getTeacherIds().remove(userId);
        } else {
            college.getStudentIds().remove(userId);
        }
        college.setUpdatedAt(LocalDateTime.now());
        collegeRepository.save(college);
    }
}
