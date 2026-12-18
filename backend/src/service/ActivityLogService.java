package service;

import dao.ActivityLogDAO;
import model.ActivityLog;

import java.sql.SQLException;
import java.util.List;

// Manages access to project activity history
public class ActivityLogService {

    private final ActivityLogDAO activityLogDAO =
            new ActivityLogDAO();

    private final ProjectService projectService =
            new ProjectService();

    // Retrieves activity history for an authorized project user
    public List<ActivityLog> getProjectActivities(
            int projectId,
            int userId) throws SQLException {

        projectService.getProjectById(
                projectId, userId);

        return activityLogDAO.getProjectActivities(
                projectId, userId);
    }
}