package dao;

import config.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.Objects;

// Manages task assignment, reassignment and withdrawal
public class TaskAssignmentDAO {

    // Updates task assignment and preserves assignment history
    public boolean assignTask(
            int taskId,
            Integer newAssignee,
            int leadId,
            String reason) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                String selectSql = """
                        SELECT t.project_id,
                               t.assigned_to,
                               t.due_date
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

                int projectId;
                Integer previousAssignee;
                LocalDate dueDate;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setInt(1, taskId);
                    statement.setInt(2, leadId);

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {

                            throw new IllegalArgumentException(
                                    "Task cannot be reassigned.");
                        }

                        projectId = result.getInt("project_id");

                        previousAssignee = result.getObject(
                                "assigned_to", Integer.class);

                        dueDate = result.getDate("due_date")
                                .toLocalDate();
                    }
                }

                if (Objects.equals(
                        previousAssignee, newAssignee)) {

                    throw new IllegalArgumentException(
                            "Select a different assignee.");
                }

                if (reason == null || reason.isBlank()) {

                    throw new IllegalArgumentException(
                            "Assignment reason is required.");
                }

                if (newAssignee != null
                        && dueDate.isBefore(LocalDate.now())) {

                    throw new IllegalArgumentException(
                            "Extend the expired deadline "
                            + "before assigning this task.");
                }

                if (newAssignee != null) {

                    validateMember(
                            connection,
                            projectId,
                            newAssignee);
                }

                if (previousAssignee != null
                        && dueDate.isBefore(LocalDate.now())) {

                    throw new IllegalArgumentException(
                            "Extend the expired deadline first.");
                }

                String updateSql = """
                        UPDATE tasks
                        SET assigned_to = ?
                        WHERE task_id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(updateSql)) {

                    if (newAssignee == null) {

                        statement.setNull(1, Types.INTEGER);

                    } else {

                        statement.setInt(1, newAssignee);
                    }

                    statement.setInt(2, taskId);

                    if (statement.executeUpdate() != 1) {

                        connection.rollback();

                        return false;
                    }
                }

                String historySql = """
                        INSERT INTO task_history
                        (task_id, changed_by, change_type,
                         old_value, new_value, remarks)
                        VALUES (?, ?, 'Assignment', ?, ?, ?)
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(historySql)) {

                    statement.setInt(1, taskId);
                    statement.setInt(2, leadId);

                    statement.setString(
                            3, getAssignmentValue(previousAssignee));

                    statement.setString(
                            4, getAssignmentValue(newAssignee));

                    statement.setString(5, reason.trim());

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

    // Validates active membership and assignment restrictions
    private void validateMember(
            Connection connection,
            int projectId,
            int userId) throws SQLException {

        String sql = """
                SELECT member_id,
                       is_assignment_restricted
                FROM project_members
                WHERE project_id = ?
                AND user_id = ?
                AND is_active = TRUE
                FOR UPDATE
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new IllegalArgumentException(
                            "Select an active project member.");
                }

                if (result.getBoolean(
                        "is_assignment_restricted")) {

                    throw new IllegalArgumentException(
                            "This member is restricted from "
                            + "receiving new tasks.");
                }
            }
        }
    }

    // Converts assignment values for history records
    private String getAssignmentValue(Integer userId) {

        return userId == null
                ? "Unassigned"
                : userId.toString();
    }
}