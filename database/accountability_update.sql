USE gpms;

-- Stores whether a member is restricted from receiving new tasks
ALTER TABLE project_members
ADD COLUMN is_assignment_restricted BOOLEAN
NOT NULL DEFAULT FALSE AFTER is_active;

-- Stores disciplinary actions taken against project members
CREATE TABLE IF NOT EXISTS member_disciplinary_actions (

    action_id INT PRIMARY KEY AUTO_INCREMENT,

    member_id INT NOT NULL,

    task_id INT DEFAULT NULL,

    action_type ENUM(
        'Warning',
        'Final Warning',
        'Assignment Restriction',
        'Restriction Removed',
        'Project Removal'
    ) NOT NULL,

    reason TEXT NOT NULL,

    action_by INT NOT NULL,

    action_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (member_id)
        REFERENCES project_members(member_id),

    FOREIGN KEY (task_id)
        REFERENCES tasks(task_id),

    FOREIGN KEY (action_by)
        REFERENCES users(user_id)
);