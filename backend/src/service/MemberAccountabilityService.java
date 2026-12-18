package service;

import dao.MemberAccountabilityDAO;
import model.DisciplinaryAction;
import model.Project;
import model.ProjectMember;

import java.sql.SQLException;
import java.util.List;

// Handles member accountability and disciplinary rules
public class MemberAccountabilityService {

    private final MemberAccountabilityDAO accountabilityDAO =
            new MemberAccountabilityDAO();

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    private final TaskDeadlineService deadlineService =
            new TaskDeadlineService();

    // Records a disciplinary action against a project member
    public boolean takeAction(
            int projectId,
            int memberId,
            Integer taskId,
            int leadId,
            String actionType,
            String reason) throws SQLException {

        Project project = projectService.getProjectById(
                projectId, leadId);

        String role = projectService.getUserRole(
                projectId, leadId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can take disciplinary actions.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Disciplinary actions require an active project.");
        }

        ProjectMember member = getProjectMember(
                projectId, memberId, leadId);

        if (!member.isActive()) {

            throw new IllegalArgumentException(
                    "This member is no longer active.");
        }

        if ("Lead".equals(member.getRole())) {

            throw new IllegalArgumentException(
                    "Disciplinary actions cannot be taken against the Lead.");
        }

        if (reason == null || reason.isBlank()) {

            throw new IllegalArgumentException(
                    "Please enter a reason for this action.");
        }

        if (actionType == null || !List.of(
                "Warning",
                "Final Warning",
                "Assignment Restriction",
                "Restriction Removed",
                "Project Removal"
        ).contains(actionType)) {

            throw new IllegalArgumentException(
                    "Invalid disciplinary action.");
        }

        return accountabilityDAO.takeAction(
                memberId,
                taskId,
                leadId,
                actionType,
                reason.trim());
    }

    // Retrieves disciplinary history with access validation
    public List<DisciplinaryAction> getActionHistory(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        ProjectMember member = validateHistoryAccess(
                projectId, memberId, userId);

        return accountabilityDAO.getActionHistory(
                member.getMemberId());
    }

    // Retrieves the total recorded deadline violations
    public int getViolationCount(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        ProjectMember member = validateHistoryAccess(
                projectId, memberId, userId);

        return deadlineService.getProjectViolationCount(
                projectId,
                member.getUserId(),
                userId);
    }

    // Counts official warnings and final warnings
    public int getWarningCount(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        List<DisciplinaryAction> actions =
                getActionHistory(
                        projectId, memberId, userId);

        int count = 0;

        for (DisciplinaryAction action : actions) {

            if ("Warning".equals(action.getActionType())
                    || "Final Warning".equals(
                            action.getActionType())) {

                count++;
            }
        }

        return count;
    }

    // Checks the current assignment restriction status
    public boolean isAssignmentRestricted(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        ProjectMember member = validateHistoryAccess(
                projectId, memberId, userId);

        return accountabilityDAO.isAssignmentRestricted(
                projectId,
                member.getUserId());
    }

    // Provides an accountability review recommendation
    public String getAccountabilityStatus(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        ProjectMember member = validateHistoryAccess(
                projectId, memberId, userId);

        if (!member.isActive()) {

            return "Removed from Project";
        }

        if (accountabilityDAO.isAssignmentRestricted(
                projectId, member.getUserId())) {

            return "Assignment Restricted";
        }

        int violations = getViolationCount(
                projectId, memberId, userId);

        if (violations >= 3) {

            return "Repeated Deadline Violations - Review Required";
        }

        if (violations > 0) {

            return "Deadline Violation Recorded";
        }

        return "No Recorded Deadline Violations";
    }

    // Allows the Lead or the concerned member to view records
    private ProjectMember validateHistoryAccess(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        projectService.getProjectById(
                projectId, userId);

        ProjectMember member = getProjectMember(
                projectId, memberId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        if (!"Lead".equals(role)
                && member.getUserId() != userId) {

            throw new IllegalArgumentException(
                    "You cannot access another member's disciplinary records.");
        }

        return member;
    }

    // Finds a membership record within the selected project
    private ProjectMember getProjectMember(
            int projectId,
            int memberId,
            int userId) throws SQLException {

        List<ProjectMember> members =
                memberService.getProjectMembers(
                        projectId, userId);

        for (ProjectMember member : members) {

            if (member.getMemberId() == memberId) {

                return member;
            }
        }

        throw new IllegalArgumentException(
                "Project member not found.");
    }
}