package service;

import model.Project;
import model.Task;

import java.sql.SQLException;
import java.util.List;

// Calculates dashboard statistics for the logged-in user
public class DashboardService {

    private final ProjectService projectService =
            new ProjectService();

    private final TaskService taskService =
            new TaskService();

    // Returns statistics using existing project and task services
    public int[] getDashboardStatistics(int userId)
            throws SQLException {

        int totalProjects = 0;
        int assignedTasks = 0;
        int completedTasks = 0;
        int overdueTasks = 0;

        List<Project> projects =
                projectService.getUserProjects(userId);

        for (Project project : projects) {

            // Excludes archived projects from statistics
            if ("Archived".equals(project.getStatus())) {

                continue;
            }

            totalProjects++;

            List<Task> tasks = taskService.getTasks(
                    project.getProjectId(), userId);

            for (Task task : tasks) {

                // Counts only tasks assigned to the current user
                if (!Integer.valueOf(userId)
                        .equals(task.getAssignedTo())) {

                    continue;
                }

                assignedTasks++;

                if ("Completed".equals(task.getStatus())) {

                    completedTasks++;
                }

                if ("Active".equals(project.getStatus())
                        && taskService.isOverdue(task)) {

                    overdueTasks++;
                }
            }
        }

        return new int[]{
                totalProjects,
                assignedTasks,
                completedTasks,
                overdueTasks
        };
    }
}