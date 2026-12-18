package dao;

import config.DatabaseConnection;
import model.Task;
import util.NumberingUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Handles database operations related to tasks
public class TaskDAO {

    private final ActivityLogDAO activityLogDAO =
            new ActivityLogDAO();

    // Creates a task with project-specific numbering
    public boolean createTask(Task task)
            throws SQLException {

        String sql = """
                INSERT INTO tasks (
                    task_number,
                    project_id,
                    task_name,
                    description,
                    assigned_to,
                    created_by,
                    priority,
                    start_date,
                    due_date,
                    original_due_date,
                    weight
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int taskNumber =
                        NumberingUtil.getNextTaskNumber(
                                connection,
                                task.getProjectId());

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setInt(1, taskNumber);

                    statement.setInt(2, task.getProjectId());

                    statement.setString(3, task.getTaskName());

                    statement.setString(4, task.getDescription());

                    statement.setObject(
                            5, task.getAssignedTo(), Types.INTEGER);

                    statement.setInt(6, task.getCreatedBy());

                    statement.setString(7, task.getPriority());

                    statement.setDate(
                            8, Date.valueOf(task.getStartDate()));

                    statement.setDate(
                            9, Date.valueOf(task.getDueDate()));

                    statement.setDate(
                            10, Date.valueOf(
                                    task.getOriginalDueDate()));

                    statement.setInt(11, task.getWeight());

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }
                }

                activityLogDAO.recordActivity(
                        connection,
                        task.getProjectId(),
                        task.getCreatedBy(),
                        "Task Created",
                        "Task #" + taskNumber
                        + " - " + task.getTaskName()
                        + " | Priority: " + task.getPriority()
                        + " | Deadline: " + task.getDueDate()
                        + " | Weight: " + task.getWeight());

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Retrieves all tasks belonging to a project
    public List<Task> getProjectTasks(int projectId)
            throws SQLException {

        String sql = """
                SELECT * FROM tasks
                WHERE project_id = ?
                ORDER BY due_date ASC, task_number ASC
                """;

        return getTasks(sql, projectId);
    }

    // Retrieves tasks assigned to a specific project member
    public List<Task> getAssignedTasks(
            int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT * FROM tasks
                WHERE project_id = ?
                AND assigned_to = ?
                ORDER BY due_date ASC, task_number ASC
                """;

        return getTasks(sql, projectId, userId);
    }

    // Executes reusable task retrieval queries
    private List<Task> getTasks(
            String sql, int... parameters)
            throws SQLException {

        List<Task> tasks = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {

                statement.setInt(i + 1, parameters[i]);
            }

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                while (resultSet.next()) {

                    tasks.add(mapTask(resultSet));
                }
            }
        }

        return tasks;
    }

    // Retrieves a single task using its internal ID
    public Task getTaskById(int taskId)
            throws SQLException {

        String sql = """
                SELECT * FROM tasks
                WHERE task_id = ?
                """;

        List<Task> tasks = getTasks(sql, taskId);

        return tasks.isEmpty() ? null : tasks.get(0);
    }

    // Retrieves and locks a task within an existing transaction
    private Task getTaskForUpdate(
            Connection connection,
            int taskId)
            throws SQLException {

        String sql = """
                SELECT * FROM tasks
                WHERE task_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                return resultSet.next()
                        ? mapTask(resultSet)
                        : null;
            }
        }
    }

    // Updates editable task details without changing numbering or deadlines
    public boolean updateTask(
            Task task,
            int userId)
            throws SQLException {

        String sql = """
                UPDATE tasks t
                JOIN projects p
                    ON p.project_id = t.project_id
                JOIN project_members pm
                    ON pm.project_id = t.project_id
                SET t.task_name = ?,
                    t.description = ?,
                    t.priority = ?,
                    t.start_date = ?,
                    t.weight = ?
                WHERE t.task_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Lead'
                AND pm.is_active = TRUE
                AND p.status = 'Active'
                AND t.status <> 'Completed'
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, task.getTaskName());

                statement.setString(2, task.getDescription());

                statement.setString(3, task.getPriority());

                statement.setDate(
                        4, Date.valueOf(task.getStartDate()));

                statement.setInt(5, task.getWeight());

                statement.setInt(6, task.getTaskId());

                statement.setInt(7, userId);

                if (statement.executeUpdate() == 0) {

                    connection.rollback();

                    return false;
                }

                activityLogDAO.recordActivity(
                        connection,
                        task.getProjectId(),
                        userId,
                        "Task Updated",
                        getTaskDetails(task)
                        + " | Priority: " + task.getPriority()
                        + " | Start date: " + task.getStartDate()
                        + " | Weight: " + task.getWeight());

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Updates task progress, status and completion time
    public boolean updateTaskProgress(
            int taskId,
            int userId,
            String status,
            int progress)
            throws SQLException {

        // Uses a grouped derived table to identify blocked tasks
        String sql = """
                UPDATE tasks t
                JOIN projects p
                    ON p.project_id = t.project_id
                JOIN project_members pm
                    ON pm.project_id = t.project_id
                    AND pm.user_id = t.assigned_to
                LEFT JOIN (
                    SELECT td.task_id
                    FROM task_dependencies td
                    JOIN tasks prerequisite
                        ON prerequisite.task_id =
                           td.depends_on_task_id
                    WHERE prerequisite.status <> 'Completed'
                    GROUP BY td.task_id
                ) blocked
                    ON blocked.task_id = t.task_id
                SET t.status = ?,
                    t.progress = ?,
                    t.completed_at = CASE
                        WHEN ? = 'Completed'
                        THEN COALESCE(t.completed_at, NOW())
                        ELSE NULL
                    END
                WHERE t.task_id = ?
                AND t.assigned_to = ?
                AND pm.is_active = TRUE
                AND p.status = 'Active'
                AND t.status <> 'Completed'
                AND t.start_date <= CURRENT_DATE
                AND blocked.task_id IS NULL
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                Task previousTask =
                        getTaskForUpdate(connection, taskId);

                if (previousTask == null
                        || previousTask.getAssignedTo() == null
                        || previousTask.getAssignedTo() != userId) {

                    connection.rollback();

                    return false;
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setString(1, status);

                    statement.setInt(2, progress);

                    statement.setString(3, status);

                    statement.setInt(4, taskId);

                    statement.setInt(5, userId);

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }
                }

                // Records only actual progress or status changes
                if (previousTask.getProgress() != progress
                        || !previousTask.getStatus().equals(status)) {

                    String action =
                            "Completed".equals(status)
                                    ? "Task Completed"
                                    : "Task Progress Updated";

                    String description =
                            getTaskDetails(previousTask)
                            + " | Progress: "
                            + previousTask.getProgress()
                            + "% -> " + progress + "%"
                            + " | Status: "
                            + previousTask.getStatus()
                            + " -> " + status;

                    activityLogDAO.recordActivity(
                            connection,
                            previousTask.getProjectId(),
                            userId,
                            action,
                            description);
                }

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                // Displays the actual error in the terminal for debugging
                e.printStackTrace();

                throw e;
            }
        }
    }

    // Returns the task number and name for activity descriptions
    private String getTaskDetails(Task task) {

        return "Task #" + task.getTaskNumber()
                + " - " + task.getTaskName();
    }

    // Converts a database record into a Task object
    private Task mapTask(ResultSet resultSet)
            throws SQLException {

        Timestamp completedAt =
                resultSet.getTimestamp("completed_at");

        return new Task(

                resultSet.getInt("task_id"),

                resultSet.getInt("task_number"),

                resultSet.getInt("project_id"),

                resultSet.getString("task_name"),

                resultSet.getString("description"),

                resultSet.getObject(
                        "assigned_to", Integer.class),

                resultSet.getInt("created_by"),

                resultSet.getString("priority"),

                resultSet.getDate(
                        "start_date").toLocalDate(),

                resultSet.getDate(
                        "due_date").toLocalDate(),

                resultSet.getDate(
                        "original_due_date").toLocalDate(),

                resultSet.getString("status"),

                resultSet.getInt("weight"),

                resultSet.getInt("progress"),

                completedAt == null
                        ? null
                        : completedAt.toLocalDateTime()
        );
    }
}