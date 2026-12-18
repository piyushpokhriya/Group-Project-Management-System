package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Represents a task within a project
public class Task {

    private final int taskId;
    private final int taskNumber;
    private final int projectId;
    private final String taskName;
    private final String description;
    private final Integer assignedTo;
    private final int createdBy;
    private final String priority;
    private final LocalDate startDate;
    private final LocalDate dueDate;
    private final LocalDate originalDueDate;
    private final String status;
    private final int weight;
    private final int progress;
    private final LocalDateTime completedAt;

    // Initializes task details
    public Task(
            int taskId,
            int taskNumber,
            int projectId,
            String taskName,
            String description,
            Integer assignedTo,
            int createdBy,
            String priority,
            LocalDate startDate,
            LocalDate dueDate,
            LocalDate originalDueDate,
            String status,
            int weight,
            int progress,
            LocalDateTime completedAt) {

        this.taskId = taskId;
        this.taskNumber = taskNumber;
        this.projectId = projectId;
        this.taskName = taskName;
        this.description = description;
        this.assignedTo = assignedTo;
        this.createdBy = createdBy;
        this.priority = priority;
        this.startDate = startDate;
        this.dueDate = dueDate;
        this.originalDueDate = originalDueDate;
        this.status = status;
        this.weight = weight;
        this.progress = progress;
        this.completedAt = completedAt;
    }

    public int getTaskId() {
        return taskId;
    }

    public int getTaskNumber() {
        return taskNumber;
    }

    public int getProjectId() {
        return projectId;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getDescription() {
        return description;
    }

    public Integer getAssignedTo() {
        return assignedTo;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public String getPriority() {
        return priority;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getOriginalDueDate() {
        return originalDueDate;
    }

    public String getStatus() {
        return status;
    }

    public int getWeight() {
        return weight;
    }

    public int getProgress() {
        return progress;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}