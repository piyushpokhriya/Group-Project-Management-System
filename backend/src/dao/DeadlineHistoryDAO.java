package dao;

import config.DatabaseConnection;
import model.DeadlineExtension;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Retrieves historical deadline extension records
public class DeadlineHistoryDAO {

    // Retrieves all deadline extensions of a task
    public List<DeadlineExtension> getDeadlineHistory(
            int taskId) throws SQLException {

        String sql = """
                SELECT e.extension_id,
                       e.task_id,
                       COALESCE(assigned_user.full_name,
                                'Unassigned') AS assigned_member,
                       e.previous_due_date,
                       e.new_due_date,
                       e.reason,
                       extended_user.full_name AS extended_by_name,
                       e.extended_at
                FROM task_deadline_extensions e
                LEFT JOIN users assigned_user
                    ON assigned_user.user_id = e.assigned_to
                JOIN users extended_user
                    ON extended_user.user_id = e.extended_by
                WHERE e.task_id = ?
                ORDER BY e.extended_at ASC,
                         e.extension_id ASC
                """;

        List<DeadlineExtension> history =
                new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    history.add(mapExtension(result));
                }
            }
        }

        return history;
    }

    // Converts a database record into a deadline extension object
    private DeadlineExtension mapExtension(
            ResultSet result) throws SQLException {

        return new DeadlineExtension(
                result.getInt("extension_id"),
                result.getInt("task_id"),
                result.getString("assigned_member"),
                result.getDate("previous_due_date")
                        .toLocalDate(),
                result.getDate("new_due_date")
                        .toLocalDate(),
                result.getString("reason"),
                result.getString("extended_by_name"),
                result.getTimestamp("extended_at")
                        .toLocalDateTime());
    }
}