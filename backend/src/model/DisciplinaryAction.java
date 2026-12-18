package model;

import java.time.LocalDateTime;

// Represents a disciplinary action taken against a project member
public class DisciplinaryAction {

    private final int actionId;
    private final int memberId;
    private final Integer taskNumber;
    private final String taskName;
    private final String actionType;
    private final String reason;
    private final String actionBy;
    private final LocalDateTime actionAt;

    public DisciplinaryAction(
            int actionId,
            int memberId,
            Integer taskNumber,
            String taskName,
            String actionType,
            String reason,
            String actionBy,
            LocalDateTime actionAt) {

        this.actionId = actionId;
        this.memberId = memberId;
        this.taskNumber = taskNumber;
        this.taskName = taskName;
        this.actionType = actionType;
        this.reason = reason;
        this.actionBy = actionBy;
        this.actionAt = actionAt;
    }

    public int getActionId() {
        return actionId;
    }

    public int getMemberId() {
        return memberId;
    }

    public Integer getTaskNumber() {
        return taskNumber;
    }

    public String getTaskName() {
        return taskName;
    }

    public String getActionType() {
        return actionType;
    }

    public String getReason() {
        return reason;
    }

    public String getActionBy() {
        return actionBy;
    }

    public LocalDateTime getActionAt() {
        return actionAt;
    }
}