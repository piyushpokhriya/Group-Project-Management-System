package service;

import dao.TaskDAO;
import dao.ProjectMemberDAO;
import dao.TaskDeadlineDAO;
import dao.MemberAccountabilityDAO;

import model.Task;
import model.Project;
import model.ProjectMember;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

// Handles task operations and business rules
public class TaskService {

    private final TaskDAO taskDAO =
            new TaskDAO();

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectMemberDAO projectMemberDAO =
            new ProjectMemberDAO();

    private final TaskDependencyService dependencyService =
            new TaskDependencyService();

    private final TaskDeadlineDAO deadlineDAO =
            new TaskDeadlineDAO();

    private final MemberAccountabilityDAO accountabilityDAO =
            new MemberAccountabilityDAO();

    // Creates a new task after validating project access and details
    public boolean createTask(
            int projectId,
            String taskName,
            String description,
            Integer assignedTo,
            int userId,
            String priority,
            LocalDate startDate,
            LocalDate dueDate,
            int weight)
            throws SQLException {

        Project project =
                validateLeadAccess(projectId, userId);

        taskName = taskName == null
                ? "" : taskName.trim();

        description = description == null
                ? "" : description.trim();

        validateTaskDetails(
                project,
                taskName,
                priority,
                startDate,
                dueDate,
                weight);

        validateAssignee(projectId, assignedTo);

        Task task = new Task(
                0,
                0,
                projectId,
                taskName,
                description,
                assignedTo,
                userId,
                priority,
                startDate,
                dueDate,
                dueDate,
                "Pending",
                weight,
                0,
                null);

        return taskDAO.createTask(task);
    }

    // Retrieves tasks according to the user's project role
    public List<Task> getTasks(
            int projectId, int userId)
            throws SQLException {

        Project project = projectService.getProjectById(
                projectId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        List<Task> tasks;

        if ("Lead".equals(role)) {

            tasks = taskDAO.getProjectTasks(projectId);

        } else {

            tasks = taskDAO.getAssignedTasks(
                    projectId, userId);
        }

        if ("Active".equals(project.getStatus())) {

            for (Task task : tasks) {

                trackMissedDeadline(task);
            }
        }

        return tasks;
    }

    // Retrieves a task after validating user access
    public Task getTaskById(
            int taskId, int userId)
            throws SQLException {

        Task task = taskDAO.getTaskById(taskId);

        if (task == null) {

            throw new IllegalArgumentException(
                    "Task not found.");
        }

        Project project = projectService.getProjectById(
                task.getProjectId(), userId);

        String role = projectService.getUserRole(
                task.getProjectId(), userId);

        if (!"Lead".equals(role)
                && !Integer.valueOf(userId)
                        .equals(task.getAssignedTo())) {

            throw new IllegalArgumentException(
                    "You do not have access to this task.");
        }

        if ("Active".equals(project.getStatus())) {

            trackMissedDeadline(task);
        }

        return task;
    }

    // Records overdue assigned tasks without duplicate violations
    private void trackMissedDeadline(Task task)
            throws SQLException {

        if (task.getAssignedTo() != null
                && isOverdue(task)) {

            deadlineDAO.recordMissedDeadline(
                    task.getTaskId());
        }
    }

    // Updates task details while preserving numbering and deadlines
    public boolean updateTask(
            int taskId,
            String taskName,
            String description,
            String priority,
            LocalDate startDate,
            int weight,
            int userId)
            throws SQLException {

        Task existingTask =
                getTaskById(taskId, userId);

        Project project = validateLeadAccess(
                existingTask.getProjectId(), userId);

        if ("Completed".equals(existingTask.getStatus())) {

            throw new IllegalArgumentException(
                    "Completed tasks cannot be edited.");
        }

        taskName = taskName == null
                ? "" : taskName.trim();

        description = description == null
                ? "" : description.trim();

        validateTaskDetails(
                project,
                taskName,
                priority,
                startDate,
                existingTask.getDueDate(),
                weight);

        Task updatedTask = new Task(
                existingTask.getTaskId(),
                existingTask.getTaskNumber(),
                existingTask.getProjectId(),
                taskName,
                description,
                existingTask.getAssignedTo(),
                existingTask.getCreatedBy(),
                priority,
                startDate,
                existingTask.getDueDate(),
                existingTask.getOriginalDueDate(),
                existingTask.getStatus(),
                weight,
                existingTask.getProgress(),
                existingTask.getCompletedAt());

        return taskDAO.updateTask(updatedTask, userId);
    }

    // Updates progress of a task assigned to the current user
    public boolean updateTaskProgress(
            int taskId,
            int userId,
            int progress)
            throws SQLException {

        Task task = getTaskById(taskId, userId);

        Project project = projectService.getProjectById(
                task.getProjectId(), userId);

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Only active project tasks can be updated.");
        }

        if (!Integer.valueOf(userId)
                .equals(task.getAssignedTo())) {

            throw new IllegalArgumentException(
                    "You can only update your assigned tasks.");
        }

        if ("Completed".equals(task.getStatus())) {

            throw new IllegalArgumentException(
                    "This task is already completed.");
        }

        if (progress < 0 || progress > 100) {

            throw new IllegalArgumentException(
                    "Progress must be between 0 and 100.");
        }

        if (LocalDate.now().isBefore(task.getStartDate())) {

            throw new IllegalArgumentException(
                    "The task start date has not arrived.");
        }

        if (isBlocked(task)) {

            throw new IllegalArgumentException(
                    "This task is blocked. Complete its "
                    + "prerequisite tasks first.");
        }

        String status;

        if (progress == 100) {

            status = "Completed";

        } else if (progress == 0) {

            status = "Pending";

        } else {

            status = "In Progress";
        }

        return taskDAO.updateTaskProgress(
                taskId, userId, status, progress);
    }

    // Checks whether an incomplete task has missed its current deadline
    public boolean isOverdue(Task task) {

        return !"Completed".equals(task.getStatus())
                && LocalDate.now().isAfter(task.getDueDate());
    }

    // Checks whether prerequisite tasks are incomplete
    public boolean isBlocked(Task task)
            throws SQLException {

        if ("Completed".equals(task.getStatus())) {

            return false;
        }

        return dependencyService.isTaskBlocked(
                task.getTaskId());
    }

    // Returns the current deadline and dependency condition
    public String getTaskCondition(Task task)
            throws SQLException {

        boolean overdue = isOverdue(task);

        boolean blocked = isBlocked(task);

        if (overdue && blocked) {

            return "Overdue + Blocked";
        }

        if (overdue) {

            return "Overdue";
        }

        if (blocked) {

            return "Blocked";
        }

        return "-";
    }

    // Validates team lead permissions for an active project
    private Project validateLeadAccess(
            int projectId, int userId)
            throws SQLException {

        Project project = projectService.getProjectById(
                projectId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can manage tasks.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Only active projects can be managed.");
        }

        return project;
    }

    // Validates common task details
    private void validateTaskDetails(
            Project project,
            String taskName,
            String priority,
            LocalDate startDate,
            LocalDate dueDate,
            int weight) {

        if (taskName.isBlank()) {

            throw new IllegalArgumentException(
                    "Task name is required.");
        }

        if (taskName.length() > 150) {

            throw new IllegalArgumentException(
                    "Task name cannot exceed 150 characters.");
        }

        if (!List.of("Low", "Medium", "High")
                .contains(priority)) {

            throw new IllegalArgumentException(
                    "Invalid task priority.");
        }

        if (startDate == null || dueDate == null) {

            throw new IllegalArgumentException(
                    "Start date and deadline are required.");
        }

        if (dueDate.isBefore(startDate)) {

            throw new IllegalArgumentException(
                    "Deadline cannot be before the start date.");
        }

        if (startDate.isBefore(project.getStartDate())) {

            throw new IllegalArgumentException(
                    "Task cannot start before the project.");
        }

        if (dueDate.isAfter(project.getDueDate())) {

            throw new IllegalArgumentException(
                    "Task deadline cannot exceed "
                    + "the project deadline.");
        }

        if (weight < 1 || weight > 10) {

            throw new IllegalArgumentException(
                    "Task weight must be between 1 and 10.");
        }
    }

    // Validates active membership and assignment eligibility
    private void validateAssignee(
            int projectId, Integer assignedTo)
            throws SQLException {

        if (assignedTo == null) {

            return;
        }

        ProjectMember member =
                projectMemberDAO.getMembership(
                        projectId, assignedTo);

        if (member == null || !member.isActive()) {

            throw new IllegalArgumentException(
                    "Task must be assigned to an "
                    + "active project member.");
        }

        if (accountabilityDAO.isAssignmentRestricted(
                projectId, assignedTo)) {

            throw new IllegalArgumentException(
                    "This member is restricted from "
                    + "receiving new tasks.");
        }
    }
}