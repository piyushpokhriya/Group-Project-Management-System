package dao;

import config.DatabaseConnection;
import model.ActivityLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Stores and retrieves project activity history
public class ActivityLogDAO {

    // Records a general project activity
    public void recordActivity(
            Connection connection,
            int projectId,
            int userId,
            String action,
            String description) throws SQLException {

        String sql = """
                INSERT INTO activity_logs
                (project_id, user_id, action, description)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);
            statement.setString(3, action);
            statement.setString(4, description);

            statement.executeUpdate();
        }
    }

    // Retrieves activity history from existing history tables
    public List<ActivityLog> getProjectActivities(
            int projectId,
            int userId) throws SQLException {

        String sql = """
                SELECT history.*
                FROM (

                    SELECT
                        a.log_id AS log_id,
                        a.project_id,
                        a.user_id AS actor_id,
                        u.full_name AS performed_by,
                        a.action,
                        a.description,
                        a.created_at,
                        NULL AS related_user_id,
                        NULL AS previous_user_id,
                        'General' AS source_type

                    FROM activity_logs a

                    JOIN users u
                        ON u.user_id = a.user_id

                    UNION ALL

                    SELECT
                        h.history_id,
                        t.project_id,
                        h.changed_by,
                        u.full_name,
                        'Task Reassigned',
                        CONCAT(
                            'Task #', t.task_number,
                            ' - ', t.task_name,
                            ' | Previous: ',
                            COALESCE(old_user.full_name,
                                     'Unassigned'),
                            ' | New: ',
                            COALESCE(new_user.full_name,
                                     'Unassigned'),
                            ' | Reason: ',
                            COALESCE(h.remarks, '-')
                        ),
                        h.changed_at,
                        new_user.user_id,
                        old_user.user_id,
                        'Assignment'

                    FROM task_history h

                    JOIN tasks t
                        ON t.task_id = h.task_id

                    JOIN users u
                        ON u.user_id = h.changed_by

                    LEFT JOIN users old_user
                        ON CAST(old_user.user_id AS CHAR)
                            = h.old_value

                    LEFT JOIN users new_user
                        ON CAST(new_user.user_id AS CHAR)
                            = h.new_value

                    WHERE h.change_type = 'Assignment'

                    UNION ALL

                    SELECT
                        e.extension_id,
                        t.project_id,
                        e.extended_by,
                        u.full_name,
                        'Deadline Extended',
                        CONCAT(
                            'Task #', t.task_number,
                            ' - ', t.task_name,
                            ' | Previous deadline: ',
                            e.previous_due_date,
                            ' | New deadline: ',
                            e.new_due_date,
                            ' | Reason: ', e.reason
                        ),
                        e.extended_at,
                        e.assigned_to,
                        NULL,
                        'Deadline'

                    FROM task_deadline_extensions e

                    JOIN tasks t
                        ON t.task_id = e.task_id

                    JOIN users u
                        ON u.user_id = e.extended_by

                    UNION ALL

                    SELECT
                        d.action_id,
                        pm.project_id,
                        d.action_by,
                        u.full_name,
                        d.action_type,
                        CONCAT(
                            'Member #', pm.member_number,
                            ' - ', member_user.full_name,
                            ' | Reason: ', d.reason
                        ),
                        d.action_at,
                        pm.user_id,
                        NULL,
                        'Disciplinary'

                    FROM member_disciplinary_actions d

                    JOIN project_members pm
                        ON pm.member_id = d.member_id

                    JOIN users u
                        ON u.user_id = d.action_by

                    JOIN users member_user
                        ON member_user.user_id = pm.user_id

                ) AS history

                JOIN project_members requester
                    ON requester.project_id = history.project_id

                WHERE history.project_id = ?
                    AND requester.user_id = ?
                    AND requester.is_active = TRUE

                    AND (
                        requester.role = 'Lead'
                        OR history.actor_id = requester.user_id
                        OR history.related_user_id = requester.user_id
                        OR history.previous_user_id = requester.user_id
                    )

                ORDER BY history.created_at DESC,
                         history.source_type,
                         history.log_id DESC
                """;

        List<ActivityLog> activities = new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    activities.add(mapActivity(result));
                }
            }
        }

        return activities;
    }

    // Converts a database record into an ActivityLog object
    private ActivityLog mapActivity(
            ResultSet result) throws SQLException {

        return new ActivityLog(
                result.getInt("log_id"),
                result.getInt("project_id"),
                result.getString("performed_by"),
                result.getString("action"),
                result.getString("description"),
                result.getTimestamp("created_at")
                        .toLocalDateTime()
        );
    }
}