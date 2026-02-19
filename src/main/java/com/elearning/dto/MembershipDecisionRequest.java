package com.elearning.dto;

import lombok.Data;

@Data
public class MembershipDecisionRequest {
    private String approverId;
    private String reason;
}
