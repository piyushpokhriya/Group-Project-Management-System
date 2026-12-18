package service;

import dao.TaskDeadlineDAO;
import dao.DeadlineHistoryDAO;

import model.Project;
import model.Task;
import model.DeadlineExtension;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

// Manages deadline operations and accountability rules
public class TaskDeadlineService {

    private final TaskDeadlineDAO deadlineDAO =
            new TaskDeadlineDAO();

    private final DeadlineHistoryDAO historyDAO =
            new DeadlineHistoryDAO();

    private final TaskService taskService =
            new TaskService();

    private final ProjectService projectService =
            new ProjectService();

    // Extends the deadline of an incomplete task
    public boolean extendDeadline(
            int taskId,
            int userId,
            LocalDate newDueDate,
            String reason) throws SQLException {

        Task task = taskService.getTaskById(
                taskId, userId);

        Project project = projectService.getProjectById(
                task.getProjectId(), userId);

        String role = projectService.getUserRole(
                task.getProjectId(), userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the project lead can extend deadlines.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "The project is not active.");
        }

        if ("Completed".equals(task.getStatus())) {

            throw new IllegalArgumentException(
                    "Completed task deadlines cannot be extended.");
        }

        return deadlineDAO.extendDeadline(
                taskId, userId, newDueDate, reason);
    }

    // Retrieves deadline history after validating task access
    public List<DeadlineExtension> getDeadlineHistory(
            int taskId, int userId) throws SQLException {

        taskService.getTaskById(taskId, userId);

        return historyDAO.getDeadlineHistory(taskId);
    }

    // Returns the total number of deadline extensions
    public int getExtensionCount(
            int taskId, int userId) throws SQLException {

        taskService.getTaskById(taskId, userId);

        return deadlineDAO.countExtensions(taskId);
    }

    // Returns extensions given to the current assigned member
    public int getMemberExtensionCount(
            int taskId, int userId) throws SQLException {

        Task task = taskService.getTaskById(
                taskId, userId);

        if (task.getAssignedTo() == null) {
            return 0;
        }

        return deadlineDAO.countMemberExtensions(
                taskId, task.getAssignedTo());
    }

    // Returns recorded missed deadlines for the current assignee
    public int getViolationCount(
            int taskId, int userId) throws SQLException {

        Task task = taskService.getTaskById(
                taskId, userId);

        if (task.getAssignedTo() == null) {
            return 0;
        }

        return deadlineDAO.countViolations(
                taskId, task.getAssignedTo());
    }

    // Returns a member's recorded violations within a project
    public int getProjectViolationCount(
            int projectId,
            int memberUserId,
            int requestingUserId) throws SQLException {

        projectService.getProjectById(
                projectId, requestingUserId);

        String role = projectService.getUserRole(
                projectId, requestingUserId);

        if (!"Lead".equals(role)
                && memberUserId != requestingUserId) {

            throw new IllegalArgumentException(
                    "You cannot access another member's violations.");
        }

        return deadlineDAO.countProjectViolations(
                projectId, memberUserId);
    }

    // Suggests a manual review based on repeated missed deadlines
    public String getAccountabilityStatus(
            int taskId, int userId) throws SQLException {

        int violations = getViolationCount(
                taskId, userId);

        if (violations >= 2) {

            return "Final warning or reassignment review";
        }

        if (violations == 1) {

            return "Warning review recommended";
        }

        return "No recorded violations";
    }
}