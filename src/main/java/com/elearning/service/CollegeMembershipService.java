package com.elearning.service;

import com.elearning.model.College;
import com.elearning.model.CollegeMembership;
import com.elearning.model.CollegeMembership.MembershipRole;
import com.elearning.model.CollegeMembership.MembershipStatus;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.model.User.TeacherType;
import com.elearning.repository.CollegeMembershipRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CollegeMembershipService {

    @Autowired
    private CollegeMembershipRepository membershipRepository;

    @Autowired
    private CollegeService collegeService;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificationService notificationService;

    public CollegeMembership requestMembership(String userId,
                                               String collegeId,
                                               MembershipRole requestedRole,
                                               String department,
                                               String year,
                                               String rollNumber) {
        User user = userService.getUserById(userId);
        College college = collegeService.getCollegeById(collegeId);

        MembershipRole role = determineRole(user, requestedRole);

        if (role == MembershipRole.TEACHER && user.getRole() != User.Role.TEACHER) {
            throw new RuntimeException("Only teacher accounts can request faculty verification");
        }
        if (role == MembershipRole.STUDENT && user.getRole() == User.Role.TEACHER) {
            throw new RuntimeException("Teacher accounts must request a teacher membership");
        }

        // ENFORCE SINGLE COLLEGE MEMBERSHIP: Check if user already has ANY approved membership
        List<CollegeMembership> existingMemberships = membershipRepository.findByUserId(userId);
        for (CollegeMembership existing : existingMemberships) {
            if (existing.getStatus() == MembershipStatus.APPROVED) {
                College existingCollege = collegeService.getCollegeById(existing.getCollegeId());
                throw new RuntimeException("You are already a member of " + existingCollege.getName() + 
                    ". Students and teachers can only belong to one college. Please contact admin if you need to change colleges.");
            }
        }

        // Check if requesting for the same college again
        Optional<CollegeMembership> existing = membershipRepository.findByUserIdAndCollegeId(userId, collegeId);
        if (existing.isPresent()) {
            CollegeMembership membership = existing.get();
            if (membership.getStatus() == MembershipStatus.PENDING) {
                throw new RuntimeException("You already have a pending request for this college");
            }
            // If previously rejected, allow re-requesting
            membership.setStatus(MembershipStatus.PENDING);
            membership.setDepartment(department);
            membership.setYear(year);
            membership.setRollNumber(rollNumber);
            membership.setRequestedAt(LocalDateTime.now());
            membership.setDecidedAt(null);
            membership.setDecidedBy(null);
            membership.setRejectionReason(null);
            CollegeMembership saved = membershipRepository.save(membership);
            userService.markPendingCollegeMembership(user.getId(), saved.getId());
            return saved;
        }

        CollegeMembership membership = new CollegeMembership();
        membership.setUserId(userId);
        membership.setCollegeId(college.getId());
        membership.setRole(role);
        membership.setDepartment(department);
        membership.setYear(year);
        membership.setRollNumber(rollNumber);
        CollegeMembership saved = membershipRepository.save(membership);
        userService.markPendingCollegeMembership(user.getId(), saved.getId());
        
        // Send notification to ALL admins about the new membership request
        System.out.println("=== NOTIFYING ADMINS ABOUT MEMBERSHIP REQUEST ===");
        List<User> admins = userService.getUsersByRole(User.Role.ADMIN);
        for (User admin : admins) {
            try {
                notificationService.createNotification(
                    admin.getId(),
                    Notification.NotificationType.PROFILE_UPDATE,
                    "New College Membership Request",
                    user.getFullName() + " (" + user.getEmail() + ") has requested " + 
                    role + " membership for " + college.getName() + ". Please review and approve/reject.",
                    saved.getId(),
                    "COLLEGE_MEMBERSHIP"
                );
                System.out.println("✅ Notified admin: " + admin.getEmail());
            } catch (Exception e) {
                System.err.println("❌ Failed to notify admin " + admin.getEmail() + ": " + e.getMessage());
            }
        }
        System.out.println("=================================================");
        
        return saved;
    }

    public CollegeMembership approveMembership(String membershipId, String approverId) {
        CollegeMembership membership = getMembership(membershipId);
        if (membership.getStatus() != MembershipStatus.PENDING) {
            throw new RuntimeException("Membership already processed");
        }
        User approver = userService.getUserById(approverId);
        enforceApprovalPermissions(membership, approver);

        membership.setStatus(MembershipStatus.APPROVED);
        membership.setDecidedAt(LocalDateTime.now());
        membership.setDecidedBy(approverId);
        membership.setRejectionReason(null);
        CollegeMembership saved = membershipRepository.save(membership);

        College college = collegeService.getCollegeById(membership.getCollegeId());
        collegeService.addApprovedMember(college.getId(), membership.getUserId(), membership.getRole());
        userService.applyCollegeMembership(membership.getUserId(), college, saved);
        
        // Send notification to user
        notificationService.createNotification(
            membership.getUserId(),
            Notification.NotificationType.MEMBERSHIP_APPROVED,
            "College Membership Approved",
            "Your " + membership.getRole() + " membership request for " + college.getName() + " has been approved!",
            membership.getId(),
            "COLLEGE_MEMBERSHIP"
        );
        
        return saved;
    }

    public CollegeMembership rejectMembership(String membershipId, String approverId, String reason) {
        CollegeMembership membership = getMembership(membershipId);
        if (membership.getStatus() != MembershipStatus.PENDING) {
            throw new RuntimeException("Membership already processed");
        }
        User approver = userService.getUserById(approverId);
        enforceApprovalPermissions(membership, approver);

        membership.setStatus(MembershipStatus.REJECTED);
        membership.setDecidedAt(LocalDateTime.now());
        membership.setDecidedBy(approverId);
        membership.setRejectionReason(reason);
        CollegeMembership saved = membershipRepository.save(membership);

        userService.clearPendingCollegeMembership(membership.getUserId(), membership.getId());
        
        // Send notification to user
        College college = collegeService.getCollegeById(membership.getCollegeId());
        String message = "Your " + membership.getRole() + " membership request for " + college.getName() + " has been rejected.";
        if (reason != null && !reason.isEmpty()) {
            message += " Reason: " + reason;
        }
        notificationService.createNotification(
            membership.getUserId(),
            Notification.NotificationType.MEMBERSHIP_REJECTED,
            "College Membership Rejected",
            message,
            membership.getId(),
            "COLLEGE_MEMBERSHIP"
        );
        
        return saved;
    }

    public List<CollegeMembership> getMembershipsByCollege(String collegeId, MembershipStatus status, MembershipRole role) {
        if (status != null && role != null) {
            return membershipRepository.findByCollegeIdAndStatusAndRole(collegeId, status, role);
        }
        if (status != null) {
            return membershipRepository.findByCollegeIdAndStatus(collegeId, status);
        }
        return membershipRepository.findByCollegeId(collegeId);
    }

    public List<CollegeMembership> getMembershipsForUser(String userId) {
        return membershipRepository.findByUserId(userId);
    }

    public List<CollegeMembership> getAllPendingMemberships(MembershipRole role) {
        if (role != null) {
            return membershipRepository.findByStatusAndRole(MembershipStatus.PENDING, role);
        }
        return membershipRepository.findByStatus(MembershipStatus.PENDING);
    }

    public CollegeMembership getMembership(String membershipId) {
        return membershipRepository.findById(membershipId)
                .orElseThrow(() -> new RuntimeException("Membership not found"));
    }

    public boolean isMembershipApproved(String membershipId) {
        if (membershipId == null) {
            return false;
        }
        return membershipRepository.findById(membershipId)
                .map(m -> m.getStatus() == MembershipStatus.APPROVED)
                .orElse(false);
    }

    public boolean hasApprovedMembership(String userId, String collegeId) {
        return membershipRepository.findByUserIdAndCollegeId(userId, collegeId)
                .map(m -> m.getStatus() == MembershipStatus.APPROVED)
                .orElse(false);
    }

    private void enforceApprovalPermissions(CollegeMembership membership, User approver) {
        // Admin can approve ALL requests (TEACHER and STUDENT) for ANY college
        if (approver.getRole() == User.Role.ADMIN) {
            return;
        }
        
        // Teachers can only approve STUDENT requests for their own college
        if (approver.getRole() == User.Role.TEACHER
                && approver.getTeacherType() == TeacherType.COLLEGE_FACULTY
                && membership.getCollegeId().equals(approver.getCollegeId())) {
            // Teachers can ONLY approve STUDENT memberships, NOT TEACHER memberships
            if (membership.getRole() == MembershipRole.STUDENT) {
                return;
            }
            throw new RuntimeException("Teachers can only approve student membership requests. Teacher requests must be approved by admin.");
        }
        
        throw new RuntimeException("Approver does not have permission to manage this membership request");
    }

    private MembershipRole determineRole(User user, MembershipRole requestedRole) {
        if (requestedRole != null) {
            return requestedRole;
        }
        if (user.getRole() == User.Role.TEACHER) {
            return MembershipRole.TEACHER;
        }
        return MembershipRole.STUDENT;
    }
}
