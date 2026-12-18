package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Represents a task deadline extension record
public class DeadlineExtension {

    private final int extensionId;
    private final int taskId;
    private final String assignedMember;
    private final LocalDate previousDueDate;
    private final LocalDate newDueDate;
    private final String reason;
    private final String extendedBy;
    private final LocalDateTime extendedAt;

    public DeadlineExtension(
            int extensionId,
            int taskId,
            String assignedMember,
            LocalDate previousDueDate,
            LocalDate newDueDate,
            String reason,
            String extendedBy,
            LocalDateTime extendedAt) {

        this.extensionId = extensionId;
        this.taskId = taskId;
        this.assignedMember = assignedMember;
        this.previousDueDate = previousDueDate;
        this.newDueDate = newDueDate;
        this.reason = reason;
        this.extendedBy = extendedBy;
        this.extendedAt = extendedAt;
    }

    public int getExtensionId() {
        return extensionId;
    }

    public int getTaskId() {
        return taskId;
    }

    public String getAssignedMember() {
        return assignedMember;
    }

    public LocalDate getPreviousDueDate() {
        return previousDueDate;
    }

    public LocalDate getNewDueDate() {
        return newDueDate;
    }

    public String getReason() {
        return reason;
    }

    public String getExtendedBy() {
        return extendedBy;
    }

    public LocalDateTime getExtendedAt() {
        return extendedAt;
    }
}
