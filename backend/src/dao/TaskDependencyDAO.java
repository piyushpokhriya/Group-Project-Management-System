package dao;

import config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Handles database operations for task dependencies
public class TaskDependencyDAO {

    private final ActivityLogDAO activityLogDAO =
            new ActivityLogDAO();

    // Adds a prerequisite task
    public boolean addDependency(
            int taskId,
            int dependsOnTaskId,
            int userId)
            throws SQLException {

        return updateDependency(
                taskId, dependsOnTaskId, userId, true);
    }

    // Removes an existing task dependency
    public boolean removeDependency(
            int taskId,
            int dependsOnTaskId,
            int userId)
            throws SQLException {

        return updateDependency(
                taskId, dependsOnTaskId, userId, false);
    }

    // Executes dependency changes and records their activities
    private boolean updateDependency(
            int taskId,
            int dependsOnTaskId,
            int userId,
            boolean add)
            throws SQLException {

        String sql = add
                ? """
                    INSERT INTO task_dependencies
                    (task_id, depends_on_task_id)
                    VALUES (?, ?)
                    """
                : """
                    DELETE FROM task_dependencies
                    WHERE task_id = ?
                    AND depends_on_task_id = ?
                    """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setInt(1, taskId);
                    statement.setInt(2, dependsOnTaskId);

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }
                }

                recordDependencyActivity(
                        connection,
                        taskId,
                        dependsOnTaskId,
                        userId,
                        add);

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Records dependency activity using project-specific task numbers
    private void recordDependencyActivity(
            Connection connection,
            int taskId,
            int dependsOnTaskId,
            int userId,
            boolean add)
            throws SQLException {

        String sql = """
                SELECT
                    t.project_id,
                    t.task_number,
                    t.task_name,
                    prerequisite.task_number
                        AS prerequisite_number,
                    prerequisite.task_name
                        AS prerequisite_name
                FROM tasks t
                JOIN tasks prerequisite
                    ON prerequisite.project_id = t.project_id
                JOIN project_members pm
                    ON pm.project_id = t.project_id
                JOIN projects p
                    ON p.project_id = t.project_id
                WHERE t.task_id = ?
                AND prerequisite.task_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Lead'
                AND pm.is_active = TRUE
                AND p.status = 'Active'
                """;

        int projectId;

        String taskDetails;

        String prerequisiteDetails;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);
            statement.setInt(2, dependsOnTaskId);
            statement.setInt(3, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new IllegalArgumentException(
                            "Invalid dependency or project access.");
                }

                projectId = result.getInt("project_id");

                taskDetails =
                        "Task #" + result.getInt("task_number")
                        + " - " + result.getString("task_name");

                prerequisiteDetails =
                        "Task #"
                        + result.getInt("prerequisite_number")
                        + " - "
                        + result.getString("prerequisite_name");
            }
        }

        String action = add
                ? "Dependency Added"
                : "Dependency Removed";

        String description = add
                ? taskDetails + " depends on "
                        + prerequisiteDetails
                : prerequisiteDetails
                        + " removed as a prerequisite of "
                        + taskDetails;

        activityLogDAO.recordActivity(
                connection,
                projectId,
                userId,
                action,
                description);
    }

    // Retrieves the prerequisite task IDs
    public List<Integer> getDependencies(int taskId)
            throws SQLException {

        String sql = """
                SELECT depends_on_task_id
                FROM task_dependencies
                WHERE task_id = ?
                """;

        List<Integer> dependencies = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    dependencies.add(
                            result.getInt("depends_on_task_id"));
                }
            }
        }

        return dependencies;
    }

    // Checks whether a dependency already exists
    public boolean dependencyExists(
            int taskId,
            int dependsOnTaskId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM task_dependencies
                WHERE task_id = ?
                AND depends_on_task_id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);
            statement.setInt(2, dependsOnTaskId);

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next();
            }
        }
    }

    // Checks whether any prerequisite task is incomplete
    public boolean isTaskBlocked(int taskId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM task_dependencies td
                JOIN tasks t
                    ON td.depends_on_task_id = t.task_id
                WHERE td.task_id = ?
                AND t.status <> 'Completed'
                LIMIT 1
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next();
            }
        }
    }
}