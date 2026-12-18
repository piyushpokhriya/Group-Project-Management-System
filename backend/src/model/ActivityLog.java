package model;

import java.time.LocalDateTime;

// Represents an activity performed within a project
public class ActivityLog {

    private final int logId;
    private final int projectId;
    private final String performedBy;
    private final String action;
    private final String description;
    private final LocalDateTime createdAt;

    public ActivityLog(
            int logId,
            int projectId,
            String performedBy,
            String action,
            String description,
            LocalDateTime createdAt) {

        this.logId = logId;
        this.projectId = projectId;
        this.performedBy = performedBy;
        this.action = action;
        this.description = description;
        this.createdAt = createdAt;
    }

    public int getLogId() {

        return logId;
    }

    public int getProjectId() {

        return projectId;
    }

    public String getPerformedBy() {

        return performedBy;
    }

    public String getAction() {

        return action;
    }

    public String getDescription() {

        return description;
    }

    public LocalDateTime getCreatedAt() {

        return createdAt;
    }
}