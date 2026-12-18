package service;

import dao.TaskDAO;
import dao.TaskDependencyDAO;
import model.Project;
import model.Task;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Handles task dependency validation and business logic
public class TaskDependencyService {

    private final TaskDAO taskDAO =
            new TaskDAO();

    private final TaskDependencyDAO dependencyDAO =
            new TaskDependencyDAO();

    private final ProjectService projectService =
            new ProjectService();

    // Creates a dependency after validating permissions and task details
    public boolean addDependency(int taskId,
                                 int dependsOnTaskId,
                                 int userId)
            throws SQLException {

        Task task = validateLeadAccess(taskId, userId);

        Task prerequisite =
                taskDAO.getTaskById(dependsOnTaskId);

        if (prerequisite == null) {

            throw new IllegalArgumentException(
                    "Prerequisite task not found.");
        }

        if (taskId == dependsOnTaskId) {

            throw new IllegalArgumentException(
                    "A task cannot depend on itself.");
        }

        if (task.getProjectId()
                != prerequisite.getProjectId()) {

            throw new IllegalArgumentException(
                    "Both tasks must belong to the same project.");
        }

        if (task.getProgress() > 0
                || !"Pending".equals(task.getStatus())) {

            throw new IllegalArgumentException(
                    "Dependencies can only be added to pending tasks.");
        }

        if (dependencyDAO.dependencyExists(
                taskId, dependsOnTaskId)) {

            throw new IllegalArgumentException(
                    "This dependency already exists.");
        }

        if (hasCircularDependency(
                dependsOnTaskId,
                taskId,
                new HashSet<>())) {

            throw new IllegalArgumentException(
                    "Circular dependencies are not allowed.");
        }

        return dependencyDAO.addDependency(
                taskId, dependsOnTaskId, userId);
    }

    // Removes a dependency from an incomplete task
    public boolean removeDependency(int taskId,
                                    int dependsOnTaskId,
                                    int userId)
            throws SQLException {

        Task task = validateLeadAccess(taskId, userId);

        if ("Completed".equals(task.getStatus())) {

            throw new IllegalArgumentException(
                    "Completed task dependencies cannot be changed.");
        }

        if (!dependencyDAO.dependencyExists(
                taskId, dependsOnTaskId)) {

            throw new IllegalArgumentException(
                    "Dependency not found.");
        }

        return dependencyDAO.removeDependency(
                taskId, dependsOnTaskId, userId);
    }

    // Retrieves prerequisite tasks after checking access
    public List<Task> getDependencies(int taskId,
                                      int userId)
            throws SQLException {

        Task task = taskDAO.getTaskById(taskId);

        if (task == null) {

            throw new IllegalArgumentException(
                    "Task not found.");
        }

        projectService.getProjectById(
                task.getProjectId(), userId);

        String role = projectService.getUserRole(
                task.getProjectId(), userId);

        if (!"Lead".equals(role)
                && !Integer.valueOf(userId)
                        .equals(task.getAssignedTo())) {

            throw new IllegalArgumentException(
                    "You do not have access to this task.");
        }

        List<Task> dependencies = new ArrayList<>();

        for (int dependencyId :
                dependencyDAO.getDependencies(taskId)) {

            Task prerequisite =
                    taskDAO.getTaskById(dependencyId);

            if (prerequisite != null) {

                dependencies.add(prerequisite);
            }
        }

        return dependencies;
    }

    // Checks whether a task has incomplete prerequisites
    public boolean isTaskBlocked(int taskId)
            throws SQLException {

        return dependencyDAO.isTaskBlocked(taskId);
    }

    // Detects circular dependencies using recursion
    private boolean hasCircularDependency(
            int currentTaskId,
            int targetTaskId,
            Set<Integer> visited)
            throws SQLException {

        if (currentTaskId == targetTaskId) {

            return true;
        }

        if (!visited.add(currentTaskId)) {

            return false;
        }

        for (int dependencyId :
                dependencyDAO.getDependencies(currentTaskId)) {

            if (hasCircularDependency(
                    dependencyId,
                    targetTaskId,
                    visited)) {

                return true;
            }
        }

        return false;
    }

    // Verifies Team Lead permissions and active project status
    private Task validateLeadAccess(int taskId,
                                    int userId)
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

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can manage dependencies.");
        }

        if (!"Active".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Dependencies can only be managed in active projects.");
        }

        return task;
    }
}