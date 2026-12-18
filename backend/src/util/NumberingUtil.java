package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Generates sequential numbers within individual projects
public final class NumberingUtil {

    private NumberingUtil() {
    }

    // Returns the next task number for a project
    public static int getNextTaskNumber(
            Connection connection, int projectId)
            throws SQLException {

        String sql = """
                SELECT COALESCE(MAX(task_number), 0) + 1
                FROM tasks
                WHERE project_id = ?
                """;

        return getNextNumber(connection, projectId, sql);
    }

    // Returns the next member number for a project
    public static int getNextMemberNumber(
            Connection connection, int projectId)
            throws SQLException {

        String sql = """
                SELECT COALESCE(MAX(member_number), 0) + 1
                FROM project_members
                WHERE project_id = ?
                """;

        return getNextNumber(connection, projectId, sql);
    }

    // Locks the project to prevent simultaneous number allocation
    private static void lockProject(
            Connection connection, int projectId)
            throws SQLException {

        if (connection.getAutoCommit()) {

            throw new SQLException(
                    "Number generation requires a transaction.");
        }

        String sql = """
                SELECT project_id
                FROM projects
                WHERE project_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                if (!resultSet.next()) {

                    throw new SQLException(
                            "Project not found.");
                }
            }
        }
    }

    // Executes the common number generation logic
    private static int getNextNumber(
            Connection connection,
            int projectId,
            String sql)
            throws SQLException {

        lockProject(connection, projectId);

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, projectId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                if (resultSet.next()) {

                    return resultSet.getInt(1);
                }

                throw new SQLException(
                        "Unable to generate the next number.");
            }
        }
    }
}