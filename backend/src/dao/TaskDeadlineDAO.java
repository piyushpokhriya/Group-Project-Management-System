package dao;

import config.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;

// Manages deadline extensions and violation records
public class TaskDeadlineDAO {

    // Records a missed deadline without duplicate entries
    private void recordViolation(
            Connection connection,
            int taskId,
            Integer assignedTo,
            LocalDate dueDate,
            boolean blocked) throws SQLException {

        if (assignedTo == null
                || !LocalDate.now().isAfter(dueDate)) {
            return;
        }

        String sql = """
                INSERT INTO task_deadline_violations
                (task_id, user_id, missed_deadline, was_blocked)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                violation_id = violation_id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);
            statement.setInt(2, assignedTo);
            statement.setDate(3, Date.valueOf(dueDate));
            statement.setBoolean(4, blocked);

            statement.executeUpdate();
        }
    }

    // Records the current missed deadline of an incomplete task
    public void recordMissedDeadline(int taskId)
            throws SQLException {

        String sql = """
                SELECT t.assigned_to, t.due_date,
                       EXISTS (
                           SELECT 1
                           FROM task_dependencies td
                           JOIN tasks prerequisite
                           ON prerequisite.task_id =
                              td.depends_on_task_id
                           WHERE td.task_id = t.task_id
                           AND prerequisite.status <> 'Completed'
                       ) AS blocked
                FROM tasks t
                JOIN projects p
                    ON p.project_id = t.project_id
                WHERE t.task_id = ?
                AND t.assigned_to IS NOT NULL
                AND t.status <> 'Completed'
                AND t.due_date < ?
                AND p.status = 'Active'
                FOR UPDATE
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setInt(1, taskId);

                    statement.setDate(
                            2, Date.valueOf(LocalDate.now()));

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (result.next()) {

                            recordViolation(
                                    connection,
                                    taskId,
                                    result.getObject(
                                            "assigned_to",
                                            Integer.class),
                                    result.getDate("due_date")
                                            .toLocalDate(),
                                    result.getBoolean("blocked"));
                        }
                    }
                }

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    // Extends a deadline and preserves its previous value
    public boolean extendDeadline(
            int taskId,
            int leadId,
            LocalDate newDueDate,
            String reason) throws SQLException {

        String selectSql = """
                SELECT t.due_date, t.assigned_to,
                       p.due_date AS project_due_date,
                       EXISTS (
                           SELECT 1
                           FROM task_dependencies td
                           JOIN tasks prerequisite
                           ON prerequisite.task_id =
                              td.depends_on_task_id
                           WHERE td.task_id = t.task_id
                           AND prerequisite.status <> 'Completed'
                       ) AS blocked
                FROM tasks t
                JOIN projects p
                    ON p.project_id = t.project_id
                JOIN project_members pm
                    ON pm.project_id = t.project_id
                WHERE t.task_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Lead'
                AND pm.is_active = TRUE
                AND p.status = 'Active'
                AND t.status <> 'Completed'
                FOR UPDATE
                """;

        String updateSql = """
                UPDATE tasks
                SET due_date = ?
                WHERE task_id = ?
                """;

        String historySql = """
                INSERT INTO task_deadline_extensions
                (task_id, assigned_to, previous_due_date,
                 new_due_date, reason, extended_by)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                LocalDate previousDueDate;
                LocalDate projectDueDate;
                Integer assignedTo;
                boolean blocked;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setInt(1, taskId);
                    statement.setInt(2, leadId);

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {

                            throw new IllegalArgumentException(
                                    "Task cannot be extended.");
                        }

                        previousDueDate = result
                                .getDate("due_date")
                                .toLocalDate();

                        projectDueDate = result
                                .getDate("project_due_date")
                                .toLocalDate();

                        assignedTo = result.getObject(
                                "assigned_to", Integer.class);

                        blocked = result.getBoolean("blocked");
                    }
                }

                if (newDueDate == null
                        || !newDueDate.isAfter(previousDueDate)
                        || newDueDate.isBefore(LocalDate.now())) {

                    throw new IllegalArgumentException(
                            "Enter a valid extended deadline.");
                }

                if (newDueDate.isAfter(projectDueDate)) {

                    throw new IllegalArgumentException(
                            "Task deadline cannot exceed project deadline.");
                }

                if (reason == null || reason.isBlank()) {

                    throw new IllegalArgumentException(
                            "Extension reason is required.");
                }

                recordViolation(
                        connection,
                        taskId,
                        assignedTo,
                        previousDueDate,
                        blocked);

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setDate(
                            1, Date.valueOf(newDueDate));

                    statement.setInt(2, taskId);

                    if (statement.executeUpdate() != 1) {

                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(historySql)) {

                    statement.setInt(1, taskId);

                    if (assignedTo == null) {
                        statement.setNull(2, Types.INTEGER);
                    } else {
                        statement.setInt(2, assignedTo);
                    }

                    statement.setDate(
                            3, Date.valueOf(previousDueDate));

                    statement.setDate(
                            4, Date.valueOf(newDueDate));

                    statement.setString(5, reason.trim());
                    statement.setInt(6, leadId);

                    statement.executeUpdate();
                }

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    // Counts all extensions of a task
    public int countExtensions(int taskId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM task_deadline_extensions
                WHERE task_id = ?
                """;

        return getCount(sql, taskId);
    }

    // Counts extensions given to a particular member
    public int countMemberExtensions(
            int taskId, int userId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM task_deadline_extensions
                WHERE task_id = ?
                AND assigned_to = ?
                """;

        return getCount(sql, taskId, userId);
    }

    // Counts recorded missed deadlines for a task and member
    public int countViolations(
            int taskId, int userId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM task_deadline_violations
                WHERE task_id = ?
                AND user_id = ?
                """;

        return getCount(sql, taskId, userId);
    }

    // Counts recorded missed deadlines across a project
    public int countProjectViolations(
            int projectId, int userId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM task_deadline_violations v
                JOIN tasks t ON t.task_id = v.task_id
                WHERE t.project_id = ?
                AND v.user_id = ?
                """;

        return getCount(sql, projectId, userId);
    }

    // Reuses the same database logic for count queries
    private int getCount(
            String sql, int... parameters) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {

                statement.setInt(i + 1, parameters[i]);
            }

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next() ? result.getInt(1) : 0;
            }
        }
    }
}