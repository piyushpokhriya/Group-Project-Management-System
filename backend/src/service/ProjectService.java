package service;

import dao.ProjectDAO;
import model.Project;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

// Handles project validation and business logic
public class ProjectService {

    private final ProjectDAO projectDAO = new ProjectDAO();

    // Creates a new project
    public boolean createProject(String projectName,
                                 String description,
                                 int userId,
                                 LocalDate startDate,
                                 LocalDate dueDate)
            throws SQLException {

        projectName = projectName.trim();
        description = description.trim();

        validateProjectDetails(
                projectName, startDate, dueDate);

        return projectDAO.createProject(
                projectName, description,
                userId, startDate, dueDate);
    }

    // Retrieves all projects accessible to the user
    public List<Project> getUserProjects(int userId)
            throws SQLException {

        return projectDAO.getUserProjects(userId);
    }

    // Retrieves projects matching the selected status
    public List<Project> getFilteredProjects(
            int userId, String status)
            throws SQLException {

        List<Project> projects = getUserProjects(userId);

        if ("All Projects".equals(status)) {
            return projects;
        }

        return projects.stream()
                .filter(project ->
                        status.equals(project.getStatus()))
                .toList();
    }

    // Retrieves a project after checking user access
    public Project getProjectById(int projectId,
                                  int userId)
            throws SQLException {

        Project project = projectDAO.getProjectById(
                projectId, userId);

        if (project == null) {

            throw new IllegalArgumentException(
                    "Project not found or access denied.");
        }

        return project;
    }

    // Updates an existing project
    public boolean updateProject(int projectId,
                                 String projectName,
                                 String description,
                                 LocalDate startDate,
                                 LocalDate dueDate,
                                 int userId)
            throws SQLException {

        Project existingProject = getProjectById(
                projectId, userId);

        validateLeadAccess(projectId, userId);

        if ("Archived".equals(existingProject.getStatus())) {

            throw new IllegalArgumentException(
                    "Archived projects cannot be edited.");
        }

        projectName = projectName.trim();
        description = description.trim();

        validateProjectDetails(
                projectName, startDate, dueDate);

        Project updatedProject = new Project(
                projectId,
                projectName,
                description,
                existingProject.getCreatedBy(),
                startDate,
                dueDate,
                existingProject.getStatus()
        );

        return projectDAO.updateProject(
                updatedProject, userId);
    }

    // Archives a project without deleting its records
    public boolean archiveProject(int projectId,
                                  int userId)
            throws SQLException {

        Project project = getProjectById(
                projectId, userId);

        validateLeadAccess(projectId, userId);

        if ("Archived".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Project is already archived.");
        }

        return projectDAO.updateProjectStatus(
                projectId, userId, "Archived");
    }

    // Restores an archived project to active status
    public boolean restoreProject(int projectId,
                                  int userId)
            throws SQLException {

        Project project = getProjectById(
                projectId, userId);

        validateLeadAccess(projectId, userId);

        if (!"Archived".equals(project.getStatus())) {

            throw new IllegalArgumentException(
                    "Only archived projects can be restored.");
        }

        return projectDAO.updateProjectStatus(
                projectId, userId, "Active");
    }

    // Retrieves the user's role within a project
    public String getUserRole(int projectId,
                              int userId)
            throws SQLException {

        return projectDAO.getUserRole(projectId, userId);
    }

    // Verifies Team Lead permissions
    private void validateLeadAccess(int projectId,
                                    int userId)
            throws SQLException {

        String role = getUserRole(projectId, userId);

        if (!"Lead".equals(role)) {

            throw new IllegalArgumentException(
                    "Only the Team Lead can perform this action.");
        }
    }

    // Validates project details and dates
    private void validateProjectDetails(
            String projectName,
            LocalDate startDate,
            LocalDate dueDate) {

        if (projectName.isEmpty()) {

            throw new IllegalArgumentException(
                    "Project name is required.");
        }

        if (projectName.length() > 150) {

            throw new IllegalArgumentException(
                    "Project name cannot exceed 150 characters.");
        }

        if (startDate == null || dueDate == null) {

            throw new IllegalArgumentException(
                    "Start date and deadline are required.");
        }

        if (dueDate.isBefore(startDate)) {

            throw new IllegalArgumentException(
                    "Deadline cannot be before the start date.");
        }
    }
}