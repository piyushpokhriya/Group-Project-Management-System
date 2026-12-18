package service;

import dao.ProjectMemberDAO;
import model.Project;
import model.ProjectMember;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

// Handles project membership validation and business logic
public class ProjectMemberService {

    private final ProjectMemberDAO memberDAO =
            new ProjectMemberDAO();

    private final ProjectService projectService =
            new ProjectService();

    // Retrieves members after verifying project access
    public List<ProjectMember> getProjectMembers(
            int projectId, int requestingUserId)
            throws SQLException {

        projectService.getProjectById(
                projectId, requestingUserId);

        return memberDAO.getProjectMembers(
                projectId, requestingUserId);
    }

    // Adds a registered user or reactivates an old member
    public boolean addMember(int projectId,
                             String email,
                             int leadId)
            throws SQLException {

        validateManagementAccess(projectId, leadId);

        email = email.trim().toLowerCase(Locale.ROOT);

        validateEmail(email);

        int userId = memberDAO.findUserIdByEmail(email);

        if (userId == -1) {

            throw new IllegalArgumentException(
                    "No registered user found with this email.");
        }

        if (userId == leadId) {

            throw new IllegalArgumentException(
                    "You are already the Team Lead.");
        }

        ProjectMember existingMember =
                memberDAO.getMembership(projectId, userId);

        if (existingMember != null) {

            if (existingMember.isActive()) {

                throw new IllegalArgumentException(
                        "This user is already a project member.");
            }

            return memberDAO.reactivateMember(
                    projectId, userId, leadId);
        }

        return memberDAO.addMember(
                projectId, userId, leadId);
    }

    // Removes a member after checking assigned tasks
    public boolean removeMember(int projectId,
                                int userId,
                                int leadId)
            throws SQLException {

        validateManagementAccess(projectId, leadId);

        ProjectMember member =
                memberDAO.getMembership(projectId, userId);

        if (member == null || !member.isActive()) {

            throw new IllegalArgumentException(
                    "Active project member not found.");
        }

        if ("Lead".equals(member.getRole())) {

            throw new IllegalArgumentException(
                    "The Team Lead cannot be removed.");
        }

        int incompleteTasks =
                memberDAO.countIncompleteTasks(
                        projectId, userId);

        if (incompleteTasks > 0) {

            throw new IllegalArgumentException(
                    "This member has " + incompleteTasks
                    + " incomplete task(s). "
                    + "Reassign them before removing the member.");
        }

        return memberDAO.removeMember(
                projectId, userId, leadId);
    }

    // Checks whether the user can manage project members
    private void validateManagementAccess(
            int projectId, int userId)
            throws SQLException {

        Project project = projectService.getProjectById(
                projectId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can manage members.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Members can only be managed in active projects.");
        }
    }

    // Validates the member's email address
    private void validateEmail(String email) {

        if (email.isEmpty()) {

            throw new IllegalArgumentException(
                    "Email address is required.");
        }

        if (email.length() > 150
                || !email.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }
    }
}