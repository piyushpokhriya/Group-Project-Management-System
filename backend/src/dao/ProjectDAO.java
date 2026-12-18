package dao;

import config.DatabaseConnection;
import model.Project;
import util.NumberingUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Handles database operations related to projects
public class ProjectDAO {

    private final ActivityLogDAO activityLogDAO =
            new ActivityLogDAO();

    // Creates a project and registers its creator as Team Lead
    public boolean createProject(
            String projectName,
            String description,
            int userId,
            LocalDate startDate,
            LocalDate dueDate)
            throws SQLException {

        String projectSql = """
                INSERT INTO projects (
                    project_name,
                    description,
                    created_by,
                    start_date,
                    due_date
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        String memberSql = """
                INSERT INTO project_members (
                    member_number,
                    project_id,
                    user_id,
                    role
                )
                VALUES (?, ?, ?, 'Lead')
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int projectId;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     projectSql,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, projectName);
                    statement.setString(2, description);
                    statement.setInt(3, userId);

                    statement.setDate(
                            4, Date.valueOf(startDate));

                    statement.setDate(
                            5, Date.valueOf(dueDate));

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }

                    try (ResultSet keys =
                                 statement.getGeneratedKeys()) {

                        if (!keys.next()) {

                            throw new SQLException(
                                    "Unable to retrieve project ID.");
                        }

                        projectId = keys.getInt(1);
                    }
                }

                // Generates the first member number for the new project
                int memberNumber =
                        NumberingUtil.getNextMemberNumber(
                                connection, projectId);

                try (PreparedStatement statement =
                             connection.prepareStatement(memberSql)) {

                    statement.setInt(1, memberNumber);
                    statement.setInt(2, projectId);
                    statement.setInt(3, userId);

                    if (statement.executeUpdate() == 0) {

                        connection.rollback();

                        return false;
                    }
                }

                activityLogDAO.recordActivity(
                        connection,
                        projectId,
                        userId,
                        "Project Created",
                        "Created project: " + projectName
                        + " | Start date: " + startDate
                        + " | Deadline: " + dueDate);

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Retrieves projects accessible to the current user
    public List<Project> getUserProjects(int userId)
            throws SQLException {

        String sql = """
                SELECT p.*
                FROM projects p
                JOIN project_members pm
                    ON p.project_id = pm.project_id
                WHERE pm.user_id = ?
                AND pm.is_active = TRUE
                ORDER BY p.created_at DESC,
                         p.project_id DESC
                """;

        return getProjects(sql, userId);
    }

    // Retrieves a specific project after checking membership
    public Project getProjectById(
            int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT p.*
                FROM projects p
                JOIN project_members pm
                    ON p.project_id = pm.project_id
                WHERE p.project_id = ?
                AND pm.user_id = ?
                AND pm.is_active = TRUE
                """;

        List<Project> projects =
                getProjects(sql, projectId, userId);

        return projects.isEmpty()
                ? null : projects.get(0);
    }

    // Executes reusable project retrieval queries
    private List<Project> getProjects(
            String sql, int... parameters)
            throws SQLException {

        List<Project> projects = new ArrayList<>();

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

                    projects.add(mapProject(resultSet));
                }
            }
        }

        return projects;
    }

    // Updates project details with Team Lead permission
    public boolean updateProject(
            Project project, int userId)
            throws SQLException {

        String sql = """
                UPDATE projects p
                JOIN project_members pm
                    ON p.project_id = pm.project_id
                SET p.project_name = ?,
                    p.description = ?,
                    p.start_date = ?,
                    p.due_date = ?
                WHERE p.project_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Lead'
                AND pm.is_active = TRUE
                AND p.status <> 'Archived'
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(
                        1, project.getProjectName());

                statement.setString(
                        2, project.getDescription());

                statement.setDate(
                        3, Date.valueOf(project.getStartDate()));

                statement.setDate(
                        4, Date.valueOf(project.getDueDate()));

                statement.setInt(
                        5, project.getProjectId());

                statement.setInt(6, userId);

                if (statement.executeUpdate() == 0) {

                    connection.rollback();

                    return false;
                }

                activityLogDAO.recordActivity(
                        connection,
                        project.getProjectId(),
                        userId,
                        "Project Updated",
                        "Updated project: "
                        + project.getProjectName()
                        + " | Start date: "
                        + project.getStartDate()
                        + " | Deadline: "
                        + project.getDueDate());

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Updates project status with Team Lead permission
    public boolean updateProjectStatus(
            int projectId,
            int userId,
            String status)
            throws SQLException {

        String sql = """
                UPDATE projects p
                JOIN project_members pm
                    ON p.project_id = pm.project_id
                SET p.status = ?
                WHERE p.project_id = ?
                AND pm.user_id = ?
                AND pm.role = 'Lead'
                AND pm.is_active = TRUE
                AND p.status <> ?
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, status);
                statement.setInt(2, projectId);
                statement.setInt(3, userId);
                statement.setString(4, status);

                if (statement.executeUpdate() == 0) {

                    connection.rollback();

                    return false;
                }

                String action = switch (status) {

                    case "Archived" -> "Project Archived";

                    case "Active" -> "Project Restored";

                    case "Completed" -> "Project Completed";

                    default -> "Project Status Updated";
                };

                activityLogDAO.recordActivity(
                        connection,
                        projectId,
                        userId,
                        action,
                        "Project status changed to: " + status);

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    // Retrieves the user's active role within a project
    public String getUserRole(
            int projectId, int userId)
            throws SQLException {

        String sql = """
                SELECT role
                FROM project_members
                WHERE project_id = ?
                AND user_id = ?
                AND is_active = TRUE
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
                        ? resultSet.getString("role")
                        : null;
            }
        }
    }

    // Converts a database record into a Project object
    private Project mapProject(ResultSet resultSet)
            throws SQLException {

        return new Project(

                resultSet.getInt("project_id"),

                resultSet.getString("project_name"),

                resultSet.getString("description"),

                resultSet.getInt("created_by"),

                resultSet.getDate(
                        "start_date").toLocalDate(),

                resultSet.getDate(
                        "due_date").toLocalDate(),

                resultSet.getString("status")
        );
    }
}