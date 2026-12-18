USE gpms;

-- Adds a column to preserve the original task deadline
ALTER TABLE tasks
ADD COLUMN original_due_date DATE AFTER due_date;

-- Initializes original deadlines for existing tasks
UPDATE tasks
SET original_due_date = due_date
WHERE original_due_date IS NULL;

-- Makes the original deadline mandatory
ALTER TABLE tasks
MODIFY COLUMN original_due_date DATE NOT NULL;


-- Stores the history of task deadline extensions
CREATE TABLE IF NOT EXISTS task_deadline_extensions (

    extension_id INT PRIMARY KEY AUTO_INCREMENT,

    task_id INT NOT NULL,

    assigned_to INT,

    previous_due_date DATE NOT NULL,

    new_due_date DATE NOT NULL,

    reason TEXT NOT NULL,

    extended_by INT NOT NULL,

    extended_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (task_id)
        REFERENCES tasks(task_id),

    FOREIGN KEY (assigned_to)
        REFERENCES users(user_id),

    FOREIGN KEY (extended_by)
        REFERENCES users(user_id),

    CHECK (new_due_date > previous_due_date)
);


-- Stores missed deadlines for individual task assignees
CREATE TABLE IF NOT EXISTS task_deadline_violations (

    violation_id INT PRIMARY KEY AUTO_INCREMENT,

    task_id INT NOT NULL,

    user_id INT NOT NULL,

    missed_deadline DATE NOT NULL,

    was_blocked BOOLEAN NOT NULL DEFAULT FALSE,

    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (task_id)
        REFERENCES tasks(task_id),

    FOREIGN KEY (user_id)
        REFERENCES users(user_id),

    UNIQUE (task_id, user_id, missed_deadline)
);