package com.elearning.repository;

import com.elearning.model.CollegeMembership;
import com.elearning.model.CollegeMembership.MembershipRole;
import com.elearning.model.CollegeMembership.MembershipStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CollegeMembershipRepository extends MongoRepository<CollegeMembership, String> {
    Optional<CollegeMembership> findByUserIdAndCollegeId(String userId, String collegeId);
    List<CollegeMembership> findByCollegeIdAndStatus(String collegeId, MembershipStatus status);
    List<CollegeMembership> findByCollegeIdAndStatusAndRole(String collegeId, MembershipStatus status, MembershipRole role);
    List<CollegeMembership> findByCollegeId(String collegeId);
    List<CollegeMembership> findByUserId(String userId);
    List<CollegeMembership> findByStatus(MembershipStatus status);
    List<CollegeMembership> findByStatusAndRole(MembershipStatus status, MembershipRole role);
}
