package service;

import dao.TaskAssignmentDAO;
import dao.MemberAccountabilityDAO;

import model.Task;
import model.Project;
import model.ProjectMember;

import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;
import java.util.Objects;

// Handles task assignment and reassignment rules
public class TaskAssignmentService {

    private final TaskAssignmentDAO assignmentDAO =
            new TaskAssignmentDAO();

    private final MemberAccountabilityDAO accountabilityDAO =
            new MemberAccountabilityDAO();

    private final TaskService taskService =
            new TaskService();

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    // Assigns, reassigns or withdraws a task
    public boolean assignTask(
            int taskId,
            Integer newAssignee,
            int userId,
            String reason) throws SQLException {

        Task task = validateAssignmentAccess(
                taskId, userId);

        if (Objects.equals(
                task.getAssignedTo(), newAssignee)) {

            throw new IllegalArgumentException(
                    "Select a different assignee.");
        }

        return assignmentDAO.assignTask(
                taskId,
                newAssignee,
                userId,
                reason);
    }

    // Retrieves active and unrestricted project members
    public List<ProjectMember> getEligibleMembers(
            int projectId,
            int userId) throws SQLException {

        List<ProjectMember> members =
                memberService.getProjectMembers(
                        projectId, userId);

        List<ProjectMember> eligibleMembers =
                new ArrayList<>();

        for (ProjectMember member : members) {

            if (member.isActive()
                    && !accountabilityDAO.isAssignmentRestricted(
                            projectId, member.getUserId())) {

                eligibleMembers.add(member);
            }
        }

        return eligibleMembers;
    }

    // Retrieves eligible members excluding the current assignee
    public List<ProjectMember> getAvailableMembers(
            int taskId, int userId) throws SQLException {

        Task task = validateAssignmentAccess(
                taskId, userId);

        return getEligibleMembers(
                        task.getProjectId(), userId)
                .stream()
                .filter(member -> !Objects.equals(
                        member.getUserId(),
                        task.getAssignedTo()))
                .toList();
    }

    // Validates permissions for assignment operations
    private Task validateAssignmentAccess(
            int taskId, int userId) throws SQLException {

        Task task = taskService.getTaskById(
                taskId, userId);

        Project project = projectService.getProjectById(
                task.getProjectId(), userId);

        String role = projectService.getUserRole(
                task.getProjectId(), userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can assign tasks.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Only active project tasks can be assigned.");
        }

        if ("Completed".equals(task.getStatus())) {

            throw new IllegalArgumentException(
                    "Completed tasks cannot be reassigned.");
        }

        return task;
    }
}