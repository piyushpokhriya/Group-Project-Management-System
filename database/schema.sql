-- Create and select the GPMS database
CREATE DATABASE IF NOT EXISTS gpms;
USE gpms;


-- 1. Users Table
-- Stores user registration and login details
CREATE TABLE IF NOT EXISTS users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);


-- 2. Projects Table
-- Stores project details, creator, deadlines and status
CREATE TABLE IF NOT EXISTS projects (
    project_id INT PRIMARY KEY AUTO_INCREMENT,
    project_name VARCHAR(150) NOT NULL,
    description TEXT,
    created_by INT NOT NULL,
    start_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status ENUM('Active', 'Completed', 'Archived')
        DEFAULT 'Active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (created_by) REFERENCES users(user_id),

    -- Ensures the deadline is not before the start date
    CHECK (due_date >= start_date)
);


-- 3. Project Members Table
-- Manages project members and their roles
CREATE TABLE IF NOT EXISTS project_members (
    member_id INT PRIMARY KEY AUTO_INCREMENT,
    project_id INT NOT NULL,
    user_id INT NOT NULL,
    role ENUM('Lead', 'Member') NOT NULL DEFAULT 'Member',

    -- Preserves membership history when a member is removed
    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (project_id) REFERENCES projects(project_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id),

    -- Prevents duplicate membership in the same project
    UNIQUE (project_id, user_id)
);


-- 4. Tasks Table
-- Stores task assignments, priorities, deadlines and progress
CREATE TABLE IF NOT EXISTS tasks (
    task_id INT PRIMARY KEY AUTO_INCREMENT,
    project_id INT NOT NULL,
    task_name VARCHAR(150) NOT NULL,
    description TEXT,
    assigned_to INT,
    created_by INT NOT NULL,
    priority ENUM('Low', 'Medium', 'High')
        NOT NULL DEFAULT 'Medium',
    start_date DATE NOT NULL,
    due_date DATE NOT NULL,
    status ENUM('Pending', 'In Progress', 'Completed')
        NOT NULL DEFAULT 'Pending',

    -- Used to calculate weighted project progress
    weight INT NOT NULL DEFAULT 1,
    progress INT NOT NULL DEFAULT 0,

    completed_at DATETIME,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (project_id) REFERENCES projects(project_id),
    FOREIGN KEY (created_by) REFERENCES users(user_id),

    -- Ensures the assigned user belongs to the same project
    FOREIGN KEY (project_id, assigned_to)
        REFERENCES project_members(project_id, user_id),

    -- Validates task dates, weight and progress
    CHECK (due_date >= start_date),
    CHECK (weight > 0),
    CHECK (progress BETWEEN 0 AND 100)
);


-- 5. Task Dependencies Table
-- Stores prerequisite relationships between tasks
CREATE TABLE IF NOT EXISTS task_dependencies (
    task_id INT NOT NULL,
    depends_on_task_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Prevents duplicate task dependencies
    PRIMARY KEY (task_id, depends_on_task_id),

    FOREIGN KEY (task_id) REFERENCES tasks(task_id),
    FOREIGN KEY (depends_on_task_id) REFERENCES tasks(task_id),

    -- Prevents a task from depending on itself
    CHECK (task_id <> depends_on_task_id)
);

-- 6. Task History Table
-- Tracks changes in task status, progress, deadlines and assignments
CREATE TABLE IF NOT EXISTS task_history (
    history_id INT PRIMARY KEY AUTO_INCREMENT,
    task_id INT NOT NULL,
    changed_by INT NOT NULL,

    -- Identifies the type of change made to the task
    change_type ENUM(
        'Status',
        'Progress',
        'Deadline',
        'Assignment',
        'Priority',
        'Weight'
    ) NOT NULL,

    -- Stores the previous and updated values
    old_value VARCHAR(255),
    new_value VARCHAR(255),

    remarks TEXT,
    changed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (task_id) REFERENCES tasks(task_id),
    FOREIGN KEY (changed_by) REFERENCES users(user_id)
);

-- 7. Activity Logs Table
-- Records important activities performed by users within a project
CREATE TABLE IF NOT EXISTS activity_logs (
    log_id INT PRIMARY KEY AUTO_INCREMENT,
    project_id INT NOT NULL,
    user_id INT NOT NULL,
    action VARCHAR(100) NOT NULL,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (project_id) REFERENCES projects(project_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);