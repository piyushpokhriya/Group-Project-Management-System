package dao;

import config.DatabaseConnection;
import model.ProjectMember;
import util.NumberingUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Handles database operations related to project members
public class ProjectMemberDAO {

    private final ActivityLogDAO activityLogDAO =
            new ActivityLogDAO();

    // Finds a registered user using their email address
    public int findUserIdByEmail(String email)
            throws SQLException {

        String sql = """
                SELECT user_id
                FROM users
                WHERE email = ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                return resultSet.next()
                        ? resultSet.getInt("user_id")
                        : -1;
            }
        }
    }

    // Retrieves active and removed members of an accessible project
    public List<ProjectMember> getProjectMembers(
            int projectId, int requestingUserId)
            throws SQLException {

        String sql = """
                SELECT pm.*, u.full_name, u.email
                FROM project_members pm
                JOIN users u
                    ON pm.user_id = u.user_id
                WHERE pm.project_id = ?
                AND EXISTS (
                    SELECT 1
                    FROM project_members requester
                    WHERE requester.project_id = pm.project_id
                    AND requester.user_id = ?
                    AND requester.is_active = TRUE
                )
                ORDER BY pm.member_number ASC
                """;

        return getMembers(
                sql, projectId, requestingUserId);
    }

    // Retrieves an existing membership, including inactive members
    public ProjectMember getMembership(
            int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT pm.*, u.full_name, u.email
                FROM project_members pm
                JOIN users u
                    ON pm.user_id = u.user_id
                WHERE pm.project_id = ?
                AND pm.user_id = ?
                """;

        List<ProjectMember> members =
                getMembers(sql, projectId, userId);

        return members.isEmpty()
                ? null : members.get(0);
    }

    // Executes reusable member retrieval queries
    private List<ProjectMember> getMembers(
            String sql, int... parameters)
            throws SQLException {

        List<ProjectMember> members =
                new ArrayList<>();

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

                    members.add(mapMember(resultSet));
                }
            }
        }

        return members;
    }

    // Adds a new member with project-specific numbering
    public boolean addMember(
            int projectId,
            int userId,
            int leadId)
            throws SQLException {

        String sql = """
                INSERT INTO project_members (
                    member_number,
                    project_id,
                    user_id,
                    role
                )
                SELECT ?, ?, ?, 'Member'
                WHERE EXISTS (
                    SELECT 1
                    FROM project_members pm
                    JOIN projects p
                        ON pm.project_id = p.project_id
                    WHERE pm.project_id = ?
                    AND pm.user_id = ?
                    AND pm.role = 'Lead'
                    AND pm.is_active = TRUE
                    AND p.status = 'Active'
                )
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int memberNumber =
                        NumberingUtil.getNextMemberNumber(
                                connection, projectId);

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setInt(1, memberNumber);
                    statement.setInt(2, projectId);
                    statement.setInt(3, userId);
                    statement.setInt(4, projectId);
                    statement.setInt(5, leadId);

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }
                }

                recordMemberActivity(
                        connection,
                        projectId,
                        userId,
                        leadId,
                        "Member Added");

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Restores an inactive member without changing their number
    public boolean reactivateMember(
            int projectId,
            int userId,
            int leadId)
            throws SQLException {

        return updateMemberStatus(
                projectId, userId, leadId, true);
    }

    // Removes a member while preserving membership history
    public boolean removeMember(
            int projectId,
            int userId,
            int leadId)
            throws SQLException {

        return updateMemberStatus(
                projectId, userId, leadId, false);
    }

    // Updates membership status after validating permissions
    private boolean updateMemberStatus(
            int projectId,
            int userId,
            int leadId,
            boolean active)
            throws SQLException {

        String sql = """
                UPDATE project_members pm
                JOIN projects p
                    ON pm.project_id = p.project_id
                JOIN project_members leader_pm
                    ON leader_pm.project_id = pm.project_id
                SET pm.is_active = ?
                WHERE pm.project_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Member'
                AND pm.is_active = ?
                AND leader_pm.user_id = ?
                AND leader_pm.role = 'Lead'
                AND leader_pm.is_active = TRUE
                AND p.status = 'Active'
                """;

        // Prevents removal of members with incomplete tasks
        if (!active) {

            sql += """
                    AND NOT EXISTS (
                        SELECT 1
                        FROM tasks t
                        WHERE t.project_id = pm.project_id
                        AND t.assigned_to = pm.user_id
                        AND t.status <> 'Completed'
                    )
                    """;
        }

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setBoolean(1, active);
                statement.setInt(2, projectId);
                statement.setInt(3, userId);
                statement.setBoolean(4, !active);
                statement.setInt(5, leadId);

                if (statement.executeUpdate() == 0) {

                    connection.rollback();

                    return false;
                }

                String action = active
                        ? "Member Reactivated"
                        : "Member Removed";

                recordMemberActivity(
                        connection,
                        projectId,
                        userId,
                        leadId,
                        action);

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                // Displays the actual error for debugging
                e.printStackTrace();

                throw e;
            }
        }
    }

    // Records membership activities using the existing transaction
    private void recordMemberActivity(
            Connection connection,
            int projectId,
            int userId,
            int leadId,
            String action)
            throws SQLException {

        String sql = """
                SELECT pm.member_number, u.full_name
                FROM project_members pm
                JOIN users u
                    ON pm.user_id = u.user_id
                WHERE pm.project_id = ?
                AND pm.user_id = ?
                """;

        String memberDetails;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                if (!resultSet.next()) {

                    throw new SQLException(
                            "Unable to retrieve member details.");
                }

                memberDetails =
                        "Member #"
                        + resultSet.getInt("member_number")
                        + " - "
                        + resultSet.getString("full_name");
            }
        }

        String description = switch (action) {

            case "Member Added" ->
                    memberDetails + " added to the project.";

            case "Member Reactivated" ->
                    memberDetails + " reactivated in the project.";

            case "Member Removed" ->
                    memberDetails + " removed from the project.";

            default -> memberDetails + " | " + action;
        };

        activityLogDAO.recordActivity(
                connection,
                projectId,
                leadId,
                action,
                description);
    }

    // Counts incomplete tasks assigned to a project member
    public int countIncompleteTasks(
            int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM tasks
                WHERE project_id = ?
                AND assigned_to = ?
                AND status <> 'Completed'
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);
            statement.setInt(2, userId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                return resultSet.next()
                        ? resultSet.getInt(1)
                        : 0;
            }
        }
    }

    // Converts a database record into a ProjectMember object
    private ProjectMember mapMember(
            ResultSet resultSet)
            throws SQLException {

        Timestamp joinedAt =
                resultSet.getTimestamp("joined_at");

        return new ProjectMember(

                resultSet.getInt("member_id"),

                resultSet.getInt("member_number"),

                resultSet.getInt("project_id"),

                resultSet.getInt("user_id"),

                resultSet.getString("full_name"),

                resultSet.getString("email"),

                resultSet.getString("role"),

                resultSet.getBoolean("is_active"),

                joinedAt == null
                        ? null
                        : joinedAt.toLocalDateTime()
        );
    }
}