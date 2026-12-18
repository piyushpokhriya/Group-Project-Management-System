# Group Project Management System (GPMS)

## Overview

Group Project Management System (GPMS) is a Java-based desktop application designed to manage group projects, organize team responsibilities, track task progress, and maintain accountability among team members.

Managing group projects often involves challenges such as uneven workload distribution, missed deadlines, incomplete tasks, and poor coordination. GPMS addresses these challenges by providing a centralized platform where team leaders can assign responsibilities, monitor project activities, manage deadlines, and track individual contributions.

The application goes beyond basic task management by incorporating task dependencies, deadline extension history, repeated deadline violation tracking, task reassignment, and member accountability.

Team leaders can review project performance and make informed decisions, while team members can manage their assigned tasks, update progress, and review their responsibilities. Historical records are maintained to ensure transparency throughout the project lifecycle.

## Key Features

### User Authentication

- User registration and login.
- Email and password validation.
- Real-time password strength indicator.
- Secure password hashing.
- Project-level role-based access control.

### Dashboard

- Overview of project and task statistics.
- Monitor assigned, completed, and overdue tasks.
- Quick access to project management.
- Refresh statistics to display updated information.

### Project Management

- Create and manage multiple projects.
- Define project descriptions, start dates, and deadlines.
- View and update project information.
- Monitor overall project progress.
- Archive and restore projects while preserving existing records.

### Team Management

- Add registered users to projects.
- Manage project-specific roles and permissions.
- Monitor individual workloads and progress.
- Remove and reactivate team members.
- Maintain permanent project-specific member numbers.
- Preserve membership history after member removal.

### Task Management

- Create tasks with descriptions, priorities, start dates, and deadlines.
- Assign tasks to eligible project members.
- Define task weights according to their importance.
- Update task details and completion progress.
- Reassign tasks with recorded reasons.
- Track pending, in-progress, and completed tasks.
- Identify overdue and blocked tasks.
- Maintain permanent project-specific task numbers.

### Task Dependencies

The application allows team leaders to define prerequisite relationships between tasks to maintain the correct order of project activities.

- Add and remove task dependencies.
- Identify tasks blocked by incomplete prerequisites.
- Prevent progress updates on blocked tasks.
- Unblock dependent tasks when their prerequisites are completed.
- Prevent circular, duplicate, and self-dependencies.

Independent tasks can continue without being affected by unrelated task delays.

### Deadline Management

The deadline management system helps team leaders monitor task delays and manage deadline extensions while maintaining historical records.

- Maintain original and current task deadlines.
- Extend deadlines with recorded reasons.
- Maintain deadline extension history.
- Identify overdue tasks and record missed deadlines.
- Track deadline extensions separately from deadline violations.
- Preserve previous deadline records after task reassignment.

### Repeated Deadline Violation Tracking

GPMS tracks recurring delays when a team member repeatedly fails to complete a task within its assigned or extended deadline.

- Track repeated deadline violations for the same task and member.
- Monitor missed deadlines across multiple tasks.
- Maintain separate violation records for different assignees.
- Record whether a task was blocked when a violation was identified.
- Preserve previous assignee records after reassignment.
- Provide accountability status based on recorded violations.

This information helps team leaders review recurring delays and determine whether a deadline extension, warning, or task reassignment is appropriate.

### Member Accountability and Disciplinary Management

The application provides an accountability mechanism for managing repeated delays and member responsibilities.

Team leaders can:

- Issue warnings and final warnings.
- Temporarily restrict new task assignments.
- Restore task assignment permissions.
- Reassign incomplete tasks.
- Remove eligible members from a project.
- Review previous warnings and disciplinary actions.

Each disciplinary action is recorded with its reason, date, time, and responsible team leader.

Team members can view their own accountability records. Disciplinary decisions remain under the control of the team leader rather than being automatically imposed by the system.

### Project and Individual Progress Tracking

GPMS uses weighted progress calculations to measure overall project completion and individual task contributions.

Tasks with higher weights contribute proportionally more to overall progress, allowing project completion to reflect the relative importance of different tasks rather than simply counting completed tasks.

### Member Workload Management

Team leaders can review individual workloads before assigning additional responsibilities.

Workload statistics include:

- Total assigned tasks.
- Pending tasks.
- In-progress tasks.
- Completed tasks.
- Overdue tasks.
- Blocked tasks.
- Individual weighted progress.

Team members can also monitor their own workload and progress.

### Activity History

The application maintains historical records of important project activities, including:

- Project creation and updates.
- Project archiving and restoration.
- Member addition, removal, and reactivation.
- Task creation and updates.
- Task progress changes.
- Task reassignment.
- Task dependency changes.
- Deadline extensions.
- Disciplinary actions.

Users can filter activities and review detailed records according to their project permissions.

## User Roles

### Team Lead

- Create and manage projects.
- Manage project members and task assignments.
- Define task priorities, weights, and dependencies.
- Monitor project progress and individual workloads.
- Manage deadline extensions and task reassignment.
- Review repeated deadline violations.
- Manage member accountability and disciplinary actions.
- View project activity history.
- Update progress on personally assigned tasks.

### Team Member

- View assigned projects and tasks.
- Update assigned task progress.
- View task dependencies and deadline history.
- Monitor personal workload and progress.
- View personal accountability records.
- Access permitted activity history.

Roles are assigned at the project level, allowing the same user to lead one project and participate as a member in another.

## Technologies Used

| Technology | Purpose |
|------------|---------|
| Java | Application development and business logic |
| Java Swing | Desktop graphical user interface |
| FlatLaf | User interface styling |
| JDBC | Database connectivity |
| MySQL | Relational database management |

## Application Design

The application follows a layered architecture that separates the user interface, business logic, data models, and database operations.

Reusable components and utility methods help reduce code duplication and maintain consistency across different modules.

## Installation and Setup

### Requirements

- Java Development Kit (JDK 26)
- MySQL Server 8.0

The required Java libraries are included in the repository.

Download or clone the repository before proceeding.

### 1. Database Setup

Start MySQL and open the MySQL command-line client from the project directory.

```bash
mysql -u root -p
```

Execute the following SQL scripts in order:

```sql
SOURCE database/schema.sql;
USE gpms;
SOURCE database/deadline_update.sql;
SOURCE database/numbering_update.sql;
SOURCE database/accountability_update.sql;
```

These scripts are required only during the initial database setup.

Exit the MySQL client:

```sql
exit;
```

### 2. Configure Database Password

Open PowerShell in the project directory and configure the MySQL password:

```powershell
$env:GPMS_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Enter MySQL password" -AsSecureString)).Password
```

### 3. Compile the Application

```powershell
javac -cp "lib/*" -d bin -sourcepath "backend/src;frontend/src" frontend/src/Main.java
```

### 4. Run the Application

```powershell
java --enable-native-access=ALL-UNNAMED -cp "bin;lib/*" Main
```

Use the same PowerShell terminal for password configuration, compilation, and execution.

## Security and Data Integrity

- Password hashing using PBKDF2 with randomly generated salts.
- Database password management through an environment variable.
- Parameterized SQL queries using prepared statements.
- Project-level role-based authorization.
- Input validation for application operations.
- Database transactions and relational integrity constraints.
- Preservation of historical records after task reassignment and member removal.

## Current Limitations

- The application requires a running MySQL Server.
- Missed deadlines are recorded during relevant application operations rather than through a background scheduling service.
- Deadline extension requests are currently communicated outside the application.
- Disciplinary actions require manual review and approval by the team leader.

## Future Enhancements

- In-app deadline extension requests with approval and rejection.
- Email notifications for task assignments and approaching deadlines.
- Email verification and password recovery.
- Exportable project progress and activity reports.
- Secure remote access for distributed teams.
- Background scheduling for deadline monitoring.