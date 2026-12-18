USE gpms;

-- Adds project-specific task numbering
ALTER TABLE tasks
ADD COLUMN task_number INT AFTER task_id;

-- Adds project-specific member numbering
ALTER TABLE project_members
ADD COLUMN member_number INT AFTER member_id;


-- Assigns sequential numbers to existing tasks in each project
UPDATE tasks AS t
JOIN (
    SELECT task_id,
           ROW_NUMBER() OVER (
               PARTITION BY project_id
               ORDER BY task_id
           ) AS new_number
    FROM tasks
) AS numbered_tasks
ON t.task_id = numbered_tasks.task_id
SET t.task_number = numbered_tasks.new_number;


-- Assigns sequential numbers to existing members in each project
UPDATE project_members AS pm
JOIN (
    SELECT member_id,
           ROW_NUMBER() OVER (
               PARTITION BY project_id
               ORDER BY member_id
           ) AS new_number
    FROM project_members
) AS numbered_members
ON pm.member_id = numbered_members.member_id
SET pm.member_number = numbered_members.new_number;


-- Makes task numbers mandatory and unique within each project
ALTER TABLE tasks
MODIFY COLUMN task_number INT NOT NULL,
ADD CONSTRAINT unique_project_task_number
UNIQUE (project_id, task_number),
ADD CONSTRAINT check_task_number
CHECK (task_number > 0);


-- Makes member numbers mandatory and unique within each project
ALTER TABLE project_members
MODIFY COLUMN member_number INT NOT NULL,
ADD CONSTRAINT unique_project_member_number
UNIQUE (project_id, member_number),
ADD CONSTRAINT check_member_number
CHECK (member_number > 0);