package com.elearning.dto;

import com.elearning.model.CollegeMembership.MembershipRole;
import lombok.Data;

@Data
public class CollegeMembershipRequest {
    private String userId;
    private MembershipRole role;
    private String department;
    private String year;
    private String rollNumber;
}
