package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "college_memberships")
public class CollegeMembership {
    @Id
    private String id;

    private String collegeId;

    private String userId;

    private MembershipRole role;

    private MembershipStatus status = MembershipStatus.PENDING;

    private String department;

    private String year;

    private String rollNumber;

    private LocalDateTime requestedAt = LocalDateTime.now();

    private LocalDateTime decidedAt;

    private String decidedBy;

    private String rejectionReason;

    public enum MembershipRole {
        STUDENT,
        TEACHER
    }

    public enum MembershipStatus {
        PENDING,
        APPROVED,
        REJECTED
    }
}
