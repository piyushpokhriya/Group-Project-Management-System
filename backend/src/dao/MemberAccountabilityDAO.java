package dao;

import config.DatabaseConnection;
import model.DisciplinaryAction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Manages member disciplinary actions and assignment restrictions
public class MemberAccountabilityDAO {

    // Records a disciplinary action and applies membership changes
    public boolean takeAction(
            int memberId,
            Integer taskId,
            int leadId,
            String actionType,
            String reason) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                String selectSql = """
                        SELECT pm.project_id,
                               pm.user_id,
                               pm.is_assignment_restricted
                        FROM project_members pm
                        JOIN projects p
                            ON p.project_id = pm.project_id
                        JOIN project_members leader
                            ON leader.project_id = pm.project_id
                        WHERE pm.member_id = ?
                        AND pm.is_active = TRUE
                        AND pm.role = 'Member'
                        AND leader.user_id = ?
                        AND leader.role = 'Lead'
                        AND leader.is_active = TRUE
                        AND p.status = 'Active'
                        FOR UPDATE
                        """;

                int projectId;
                int memberUserId;
                boolean restricted;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setInt(1, memberId);
                    statement.setInt(2, leadId);

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {

                            throw new IllegalArgumentException(
                                    "Action is not permitted.");
                        }

                        projectId = result.getInt("project_id");

                        memberUserId = result.getInt("user_id");

                        restricted = result.getBoolean(
                                "is_assignment_restricted");
                    }
                }

                if (reason == null || reason.isBlank()) {

                    throw new IllegalArgumentException(
                            "Action reason is required.");
                }

                if (taskId != null) {

                    validateRelatedTask(
                            connection,
                            taskId,
                            projectId,
                            memberUserId);
                }

                switch (actionType) {

                    case "Warning", "Final Warning" -> {
                        // Warning actions only create history records
                    }

                    case "Assignment Restriction" -> {

                        if (restricted) {

                            throw new IllegalArgumentException(
                                    "Member is already restricted.");
                        }

                        updateRestriction(
                                connection, memberId, true);
                    }

                    case "Restriction Removed" -> {

                        if (!restricted) {

                            throw new IllegalArgumentException(
                                    "Member is not restricted.");
                        }

                        updateRestriction(
                                connection, memberId, false);
                    }

                    case "Project Removal" -> {

                        if (hasIncompleteTasks(
                                connection,
                                projectId,
                                memberUserId)) {

                            throw new IllegalArgumentException(
                                    "Withdraw or reassign incomplete "
                                    + "tasks before removing this member.");
                        }

                        removeMember(connection, memberId);
                    }

                    default -> throw new IllegalArgumentException(
                            "Invalid disciplinary action.");
                }

                recordAction(
                        connection,
                        memberId,
                        taskId,
                        leadId,
                        actionType,
                        reason.trim());

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Validates a task's relationship with the selected member
    private void validateRelatedTask(
            Connection connection,
            int taskId,
            int projectId,
            int memberUserId) throws SQLException {

        String sql = """
                SELECT t.task_id
                FROM tasks t
                WHERE t.task_id = ?
                AND t.project_id = ?
                AND (
                    t.assigned_to = ?
                    OR EXISTS (
                        SELECT 1
                        FROM task_deadline_violations v
                        WHERE v.task_id = t.task_id
                        AND v.user_id = ?
                    )
                )
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, taskId);
            statement.setInt(2, projectId);
            statement.setInt(3, memberUserId);
            statement.setInt(4, memberUserId);

            try (ResultSet result =
                         statement.executeQuery()) {

                if (!result.next()) {

                    throw new IllegalArgumentException(
                            "Invalid task for this member.");
                }
            }
        }
    }

    // Enables or removes assignment restrictions
    private void updateRestriction(
            Connection connection,
            int memberId,
            boolean restricted) throws SQLException {

        String sql = """
                UPDATE project_members
                SET is_assignment_restricted = ?
                WHERE member_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setBoolean(1, restricted);
            statement.setInt(2, memberId);

            statement.executeUpdate();
        }
    }

    // Checks whether the member has incomplete assigned tasks
    private boolean hasIncompleteTasks(
            Connection connection,
            int projectId,
            int userId) throws SQLException {

        String sql = """
                SELECT task_id
                FROM tasks
                WHERE project_id = ?
                AND assigned_to = ?
                AND status <> 'Completed'
                LIMIT 1
                FOR UPDATE
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next();
            }
        }
    }

    // Removes project access without deleting membership history
    private void removeMember(
            Connection connection,
            int memberId) throws SQLException {

        String sql = """
                UPDATE project_members
                SET is_active = FALSE
                WHERE member_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, memberId);

            statement.executeUpdate();
        }
    }

    // Stores a disciplinary action in the member's history
    private void recordAction(
            Connection connection,
            int memberId,
            Integer taskId,
            int leadId,
            String actionType,
            String reason) throws SQLException {

        String sql = """
                INSERT INTO member_disciplinary_actions
                (member_id, task_id, action_type,
                 reason, action_by)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, memberId);

            if (taskId == null) {

                statement.setNull(2, Types.INTEGER);

            } else {

                statement.setInt(2, taskId);
            }

            statement.setString(3, actionType);
            statement.setString(4, reason);
            statement.setInt(5, leadId);

            statement.executeUpdate();
        }
    }

    // Checks whether a member can receive new task assignments
    public boolean isAssignmentRestricted(
            int projectId,
            int userId) throws SQLException {

        String sql = """
                SELECT is_assignment_restricted
                FROM project_members
                WHERE project_id = ?
                AND user_id = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet result =
                         statement.executeQuery()) {

                return result.next()
                        && result.getBoolean(
                                "is_assignment_restricted");
            }
        }
    }

    // Retrieves the disciplinary history of a project member
    public List<DisciplinaryAction> getActionHistory(
            int memberId) throws SQLException {

        String sql = """
                SELECT a.action_id,
                       a.member_id,
                       t.task_number,
                       t.task_name,
                       a.action_type,
                       a.reason,
                       u.full_name AS action_by_name,
                       a.action_at
                FROM member_disciplinary_actions a
                LEFT JOIN tasks t
                    ON t.task_id = a.task_id
                JOIN users u
                    ON u.user_id = a.action_by
                WHERE a.member_id = ?
                ORDER BY a.action_at ASC,
                         a.action_id ASC
                """;

        List<DisciplinaryAction> actions =
                new ArrayList<>();

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, memberId);

            try (ResultSet result =
                         statement.executeQuery()) {

                while (result.next()) {

                    actions.add(new DisciplinaryAction(
                            result.getInt("action_id"),
                            result.getInt("member_id"),
                            result.getObject(
                                    "task_number", Integer.class),
                            result.getString("task_name"),
                            result.getString("action_type"),
                            result.getString("reason"),
                            result.getString("action_by_name"),
                            result.getTimestamp("action_at")
                                    .toLocalDateTime()));
                }
            }
        }

        return actions;
    }
}