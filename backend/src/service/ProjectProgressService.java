package service;

import model.Task;

import java.sql.SQLException;
import java.util.List;

// Calculates project progress and individual member workload
public class ProjectProgressService {

    private final TaskService taskService =
            new TaskService();

    private final ProjectService projectService =
            new ProjectService();

    // Calculates overall weighted project progress
    public double getProjectProgress(
            int projectId,
            int userId) throws SQLException {

        validateLeadAccess(projectId, userId);

        List<Task> tasks =
                taskService.getTasks(projectId, userId);

        return calculateWeightedProgress(tasks);
    }

    // Calculates progress of tasks assigned to a member
    public double getMemberProgress(
            int projectId,
            int memberUserId,
            int userId) throws SQLException {

        List<Task> tasks = getMemberTasks(
                projectId, memberUserId, userId);

        return calculateWeightedProgress(tasks);
    }

    // Calculates weighted progress using task weights
    private double calculateWeightedProgress(
            List<Task> tasks) {

        double weightedProgress = 0;

        int totalWeight = 0;

        for (Task task : tasks) {

            weightedProgress +=
                    task.getWeight() * task.getProgress();

            totalWeight += task.getWeight();
        }

        if (totalWeight == 0) {

            return 0;
        }

        return weightedProgress / totalWeight;
    }

    // Returns workload statistics for a project member
    public int[] getMemberWorkload(
            int projectId,
            int memberUserId,
            int userId) throws SQLException {

        List<Task> tasks = getMemberTasks(
                projectId, memberUserId, userId);

        int total = tasks.size();
        int pending = 0;
        int inProgress = 0;
        int completed = 0;
        int overdue = 0;
        int blocked = 0;

        for (Task task : tasks) {

            switch (task.getStatus()) {

                case "Pending":
                    pending++;
                    break;

                case "In Progress":
                    inProgress++;
                    break;

                case "Completed":
                    completed++;
                    break;
            }

            if (taskService.isOverdue(task)) {

                overdue++;
            }

            if (taskService.isBlocked(task)) {

                blocked++;
            }
        }

        return new int[]{
                total,
                pending,
                inProgress,
                completed,
                overdue,
                blocked
        };
    }

    // Retrieves tasks assigned to a specific member
    private List<Task> getMemberTasks(
            int projectId,
            int memberUserId,
            int userId) throws SQLException {

        projectService.getProjectById(
                projectId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        if (!"Lead".equals(role)
                && memberUserId != userId) {

            throw new IllegalArgumentException(
                    "You can only view your own workload.");
        }

        return taskService.getTasks(projectId, userId)
                .stream()
                .filter(task ->
                        task.getAssignedTo() != null
                        && task.getAssignedTo() == memberUserId)
                .toList();
    }

    // Validates access to overall project progress
    private void validateLeadAccess(
            int projectId,
            int userId) throws SQLException {

        projectService.getProjectById(
                projectId, userId);

        String role = projectService.getUserRole(
                projectId, userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can view overall project progress.");
        }
    }
}