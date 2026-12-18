package model;

import java.time.LocalDateTime;

// Represents a user's membership within a project
public class ProjectMember {

    private final int memberId;
    private final int memberNumber;
    private final int projectId;
    private final int userId;
    private final String fullName;
    private final String email;
    private final String role;
    private final boolean active;
    private final LocalDateTime joinedAt;

    // Initializes project membership details
    public ProjectMember(
            int memberId,
            int memberNumber,
            int projectId,
            int userId,
            String fullName,
            String email,
            String role,
            boolean active,
            LocalDateTime joinedAt) {

        this.memberId = memberId;
        this.memberNumber = memberNumber;
        this.projectId = projectId;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.active = active;
        this.joinedAt = joinedAt;
    }

    public int getMemberId() {
        return memberId;
    }

    public int getMemberNumber() {
        return memberNumber;
    }

    public int getProjectId() {
        return projectId;
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}