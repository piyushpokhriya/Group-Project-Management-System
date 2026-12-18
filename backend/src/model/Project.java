package model;

import java.time.LocalDate;

// Represents a project and its basic information
public class Project {

    private int projectId;
    private String projectName;
    private String description;
    private int createdBy;
    private LocalDate startDate;
    private LocalDate dueDate;
    private String status;

    public Project(int projectId,
                   String projectName,
                   String description,
                   int createdBy,
                   LocalDate startDate,
                   LocalDate dueDate,
                   String status) {

        this.projectId = projectId;
        this.projectName = projectName;
        this.description = description;
        this.createdBy = createdBy;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.status = status;
    }

    public int getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getDescription() {
        return description;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getStatus() {
        return status;
    }
}
