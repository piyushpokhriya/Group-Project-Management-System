package tasks;

import components.UITheme;
import components.RefreshUtil;
import model.Project;
import model.ProjectMember;
import model.Task;
import model.User;
import service.ProjectService;
import service.ProjectMemberService;
import service.TaskService;
import service.TaskDeadlineService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;

// Displays and manages project tasks
public class TasksPanel extends JPanel {

    private final User user;

    private final TaskService taskService =
            new TaskService();

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    private final TaskDeadlineService deadlineService =
            new TaskDeadlineService();

    private List<Task> tasks = new ArrayList<>();

    private Map<Integer, String> memberNames =
            new HashMap<>();

    private Map<Integer, String> taskConditions =
            new HashMap<>();

    private int loadedProjectId = -1;

    private boolean loadingProjects = false;
    private boolean canManage = false;
    private boolean loadSuccessful = false;

    private final JComboBox<Project> projectComboBox =
            new JComboBox<>();

    private final JButton createButton =
            new JButton("New Task");

    private final JButton viewButton =
            new JButton("View Task");

    private final JButton editButton =
            new JButton("Edit Task");

    private final JButton progressButton =
            new JButton("Update Progress");

    private final JButton dependencyButton =
            new JButton("Dependencies");

    private final JButton extendDeadlineButton =
            new JButton("Extend Deadline");

    private final JButton deadlineHistoryButton =
            new JButton("Deadline History");

    private final JButton assignmentButton =
            new JButton("Assign / Reassign");

    private final JLabel messageLabel = new JLabel(" ");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Task No.",
                            "Task Name",
                            "Assigned To",
                            "Priority",
                            "Deadline",
                            "Status",
                            "Progress",
                            "Weight",
                            "Condition"
                    }, 0) {

                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }

                @Override
                public Class<?> getColumnClass(int column) {

                    if (column == 0 || column == 7) {
                        return Integer.class;
                    }

                    return String.class;
                }
            };

    private final JTable taskTable =
            new JTable(tableModel);

    public TasksPanel(User user) {

        this.user = user;

        setLayout(new BorderLayout(0, 20));

        setBackground(UITheme.BACKGROUND);

        setBorder(new EmptyBorder(25, 25, 25, 25));

        add(createHeaderPanel(), BorderLayout.NORTH);
        add(createTablePanel(), BorderLayout.CENTER);
        add(createBottomPanel(), BorderLayout.SOUTH);

        updateActionButtons();
    }

    // Creates the heading and project selection controls
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 18));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("My Tasks");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Manage tasks, track progress and dependencies.");

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);
        headingPanel.add(Box.createVerticalStrut(6));
        headingPanel.add(subtitle);

        panel.add(headingPanel, BorderLayout.NORTH);

        JPanel controls = new JPanel(
                new BorderLayout(15, 0));

        controls.setOpaque(false);

        JPanel projectPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));

        projectPanel.setOpaque(false);

        JLabel projectLabel =
                new JLabel("Select Project:");

        projectLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        configureProjectComboBox();

        projectComboBox.setPreferredSize(
                new Dimension(260, 40));

        projectComboBox.addActionListener(e -> {

            if (!loadingProjects) {
                refreshTasks(false);
            }
        });

        projectPanel.add(projectLabel);
        projectPanel.add(projectComboBox);

        UITheme.stylePrimaryButton(createButton);

        createButton.addActionListener(
                e -> openTaskForm(null));

        controls.add(projectPanel, BorderLayout.CENTER);
        controls.add(createButton, BorderLayout.EAST);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    // Displays project names and status
    private void configureProjectComboBox() {

        projectComboBox.setRenderer(
                new DefaultListCellRenderer() {

                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean isSelected,
                            boolean cellHasFocus) {

                        super.getListCellRendererComponent(
                                list, value, index,
                                isSelected, cellHasFocus);

                        if (value instanceof Project project) {

                            setText(
                                    project.getProjectName()
                                    + " ("
                                    + project.getStatus()
                                    + ")");

                        } else {

                            setText("No projects available");
                        }

                        return this;
                    }
                });
    }

    // Creates the task table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBackground(UITheme.WHITE);

        taskTable.setRowHeight(42);
        taskTable.setBackground(UITheme.WHITE);
        taskTable.setForeground(UITheme.TEXT);

        taskTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        taskTable.setFillsViewportHeight(true);
        taskTable.setAutoCreateRowSorter(true);

        taskTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        taskTable.setShowVerticalLines(false);
        taskTable.setShowHorizontalLines(true);
        taskTable.setGridColor(UITheme.BORDER);

        taskTable.getTableHeader()
                .setReorderingAllowed(false);

        taskTable.getTableHeader().setPreferredSize(
                new Dimension(0, 40));

        taskTable.getTableHeader().setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        int[] columnWidths = {
                75, 180, 140, 90, 110,
                110, 90, 75, 160
        };

        for (int i = 0; i < columnWidths.length; i++) {

            taskTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        configureConditionRenderer();

        taskTable.getSelectionModel()
                .addListSelectionListener(
                        e -> updateActionButtons());

        JScrollPane scrollPane =
                new JScrollPane(taskTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Highlights overdue and blocked conditions
    private void configureConditionRenderer() {

        taskTable.getColumnModel()
                .getColumn(8)
                .setCellRenderer(
                        new DefaultTableCellRenderer() {

                    @Override
                    public Component getTableCellRendererComponent(
                            JTable table,
                            Object value,
                            boolean isSelected,
                            boolean hasFocus,
                            int row,
                            int column) {

                        super.getTableCellRendererComponent(
                                table, value,
                                isSelected, hasFocus,
                                row, column);

                        String condition =
                                String.valueOf(value);

                        if (isSelected) {

                            setForeground(
                                    table.getSelectionForeground());

                        } else if (condition.contains("Overdue")) {

                            setForeground(UITheme.ERROR);

                        } else if (condition.contains("Blocked")) {

                            setForeground(UITheme.WARNING);

                        } else {

                            setForeground(UITheme.SECONDARY_TEXT);
                        }

                        return this;
                    }
                });
    }

    // Creates reusable action button panels
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton refreshButton = new JButton("Refresh");

        UITheme.styleSecondaryButton(viewButton);
        UITheme.styleSecondaryButton(editButton);
        UITheme.stylePrimaryButton(progressButton);
        UITheme.styleSecondaryButton(dependencyButton);
        UITheme.styleSecondaryButton(extendDeadlineButton);
        UITheme.styleSecondaryButton(deadlineHistoryButton);
        UITheme.styleSecondaryButton(assignmentButton);
        UITheme.styleSecondaryButton(refreshButton);

        viewButton.addActionListener(
                e -> viewTask());

        editButton.addActionListener(
                e -> editTask());

        progressButton.addActionListener(
                e -> updateTaskProgress());

        dependencyButton.addActionListener(
                e -> openDependencyDialog());

        extendDeadlineButton.addActionListener(
                e -> openDeadlineDialog());

        deadlineHistoryButton.addActionListener(
                e -> openDeadlineHistoryDialog());

        assignmentButton.addActionListener(
                e -> openAssignmentDialog());

        refreshButton.addActionListener(
                e -> loadProjects(true));

        JPanel firstRow = UITheme.createButtonPanel(
                viewButton,
                editButton,
                progressButton,
                assignmentButton
        );

        JPanel secondRow = UITheme.createButtonPanel(
                dependencyButton,
                extendDeadlineButton,
                deadlineHistoryButton,
                refreshButton
        );

        JPanel buttons = new JPanel();

        buttons.setLayout(
                new BoxLayout(buttons, BoxLayout.Y_AXIS));

        buttons.setOpaque(false);

        firstRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        secondRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        buttons.add(firstRow);
        buttons.add(Box.createVerticalStrut(8));
        buttons.add(secondRow);

        panel.add(messageLabel, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    // Refreshes projects when the module is opened
    public void refreshProjects() {

        loadProjects(false);
    }

    // Loads projects while preserving the selected project
    private void loadProjects(boolean manualRefresh) {

        loadSuccessful = false;

        Project selectedProject =
                (Project) projectComboBox.getSelectedItem();

        int selectedProjectId = selectedProject == null
                ? -1
                : selectedProject.getProjectId();

        try {

            List<Project> projects =
                    projectService.getUserProjects(
                            user.getUserId());

            loadingProjects = true;

            projectComboBox.removeAllItems();

            for (Project project : projects) {

                projectComboBox.addItem(project);

                if (project.getProjectId()
                        == selectedProjectId) {

                    projectComboBox.setSelectedItem(project);
                }
            }

        } catch (SQLException | IllegalArgumentException e) {

            canManage = false;

            showMessage(
                    RefreshUtil.getErrorMessage(), true);

            updateActionButtons();

            return;

        } finally {

            loadingProjects = false;
        }

        refreshTasks(manualRefresh);
    }

    // Clears loaded task information
    private void clearTaskData() {

        canManage = false;
        loadSuccessful = false;
        loadedProjectId = -1;

        tasks = new ArrayList<>();

        memberNames.clear();
        taskConditions.clear();

        tableModel.setRowCount(0);
    }

    // Creates a snapshot for comparing task changes
    private Map<Integer, String> createTaskSnapshot(
            List<Task> taskList,
            Map<Integer, String> names,
            Map<Integer, String> conditions) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (Task task : taskList) {

            String details = Arrays.asList(
                    task.getTaskNumber(),
                    task.getTaskName(),
                    task.getDescription(),
                    task.getAssignedTo(),
                    names.get(task.getAssignedTo()),
                    task.getPriority(),
                    task.getStartDate(),
                    task.getDueDate(),
                    task.getOriginalDueDate(),
                    task.getStatus(),
                    task.getProgress(),
                    task.getWeight(),
                    task.getCompletedAt(),
                    conditions.get(task.getTaskId())
            ).stream()
                    .map(value -> value == null
                            ? "-1:"
                            : value.toString().length()
                              + ":" + value)
                    .reduce("", String::concat);

            snapshot.put(task.getTaskId(), details);
        }

        return snapshot;
    }

    // Reloads tasks and detects changes after successful loading
    private void refreshTasks(boolean manualRefresh) {

        loadSuccessful = false;

        Project project =
                (Project) projectComboBox.getSelectedItem();

        if (project == null) {

            clearTaskData();

            showMessage("No project selected.", false);

            updateActionButtons();

            return;
        }

        boolean sameProject =
                loadedProjectId == project.getProjectId();

        Map<Integer, String> oldData =
                createTaskSnapshot(
                        tasks,
                        memberNames,
                        taskConditions);

        try {

            String role = projectService.getUserRole(
                    project.getProjectId(),
                    user.getUserId());

            Map<Integer, String> newMemberNames =
                    loadMemberNames(project.getProjectId());

            List<Task> newTasks =
                    taskService.getTasks(
                            project.getProjectId(),
                            user.getUserId());

            Map<Integer, String> newConditions =
                    new HashMap<>();

            for (Task task : newTasks) {

                newConditions.put(
                        task.getTaskId(),
                        taskService.getTaskCondition(task));
            }

            Map<Integer, String> newData =
                    createTaskSnapshot(
                            newTasks,
                            newMemberNames,
                            newConditions);

            // Replaces displayed data only after successful loading
            tasks = newTasks;
            memberNames = newMemberNames;
            taskConditions = newConditions;

            loadedProjectId = project.getProjectId();

            canManage = "Lead".equals(role)
                    && "Active".equals(project.getStatus());

            populateTaskTable();

            loadSuccessful = true;

            if (manualRefresh && sameProject) {

                showMessage(
                        RefreshUtil.getRefreshMessage(
                                oldData, newData), false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else if (manualRefresh) {

                showMessage(
                        "Refreshed successfully. "
                        + tasks.size() + " task(s) found. | "
                        + RefreshUtil.getRefreshTime(), false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else {

                showMessage(
                        tasks.size() + " task(s) found.", false);
            }

        } catch (SQLException | IllegalArgumentException e) {

            if (!sameProject
                    || e instanceof IllegalArgumentException) {

                clearTaskData();
            }

            canManage = false;
            loadSuccessful = false;

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }

        updateActionButtons();
    }

    // Populates the table using project-specific task numbers
    private void populateTaskTable() {

        tableModel.setRowCount(0);

        for (Task task : tasks) {

            tableModel.addRow(new Object[]{
                    task.getTaskNumber(),
                    task.getTaskName(),
                    getAssigneeName(task.getAssignedTo()),
                    task.getPriority(),
                    task.getDueDate().toString(),
                    task.getStatus(),
                    task.getProgress() + "%",
                    task.getWeight(),
                    taskConditions.get(task.getTaskId())
            });
        }
    }

    // Loads project member names
    private Map<Integer, String> loadMemberNames(
            int projectId)
            throws SQLException {

        Map<Integer, String> names =
                new HashMap<>();

        List<ProjectMember> members =
                memberService.getProjectMembers(
                        projectId,
                        user.getUserId());

        for (ProjectMember member : members) {

            names.put(
                    member.getUserId(),
                    member.getFullName());
        }

        return names;
    }

    // Returns the assigned member's name
    private String getAssigneeName(Integer assignedTo) {

        if (assignedTo == null) {

            return "Unassigned";
        }

        return memberNames.getOrDefault(
                assignedTo, "Unknown Member");
    }

    // Retrieves the selected task after table sorting
    private Task getSelectedTask() {

        int selectedRow = taskTable.getSelectedRow();

        if (selectedRow == -1) {

            return null;
        }

        int modelRow =
                taskTable.convertRowIndexToModel(selectedRow);

        if (modelRow < 0 || modelRow >= tasks.size()) {

            return null;
        }

        return tasks.get(modelRow);
    }

    // Enables buttons according to permissions and task conditions
    private void updateActionButtons() {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        Task task = getSelectedTask();

        boolean selected = task != null;

        boolean activeProject = loadSuccessful
                && project != null
                && "Active".equals(project.getStatus())
                && project.getProjectId() == loadedProjectId;

        boolean incomplete = selected
                && !"Completed".equals(task.getStatus());

        boolean ownTask = selected
                && Integer.valueOf(user.getUserId())
                        .equals(task.getAssignedTo());

        boolean blocked = selected
                && taskConditions.getOrDefault(
                        task.getTaskId(), "")
                        .contains("Blocked");

        boolean manageableTask =
                activeProject && canManage && incomplete;

        createButton.setEnabled(
                activeProject && canManage);

        viewButton.setEnabled(
                loadSuccessful && selected);

        editButton.setEnabled(manageableTask);

        extendDeadlineButton.setEnabled(manageableTask);

        assignmentButton.setEnabled(manageableTask);

        deadlineHistoryButton.setEnabled(
                loadSuccessful && selected);

        dependencyButton.setEnabled(
                loadSuccessful && selected);

        progressButton.setEnabled(
                activeProject
                && incomplete
                && ownTask
                && !blocked);

        progressButton.setToolTipText(
                blocked
                        ? "Complete prerequisite tasks first."
                        : null);
    }

    // Opens the task creation or editing form
    private void openTaskForm(Task task) {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        if (project == null
                || !canManage
                || !loadSuccessful) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        TaskFormDialog dialog =
                new TaskFormDialog(
                        owner, user, project, task);

        dialog.setVisible(true);

        refreshTasks(false);
    }

    // Displays complete task information and deadline statistics
    private void viewTask() {

        Task task = getSelectedTask();

        if (task == null || !loadSuccessful) {

            return;
        }

        try {

            task = taskService.getTaskById(
                    task.getTaskId(),
                    user.getUserId());

            String details =
                    "Task No.: " + task.getTaskNumber()
                    + "\nTask Name: " + task.getTaskName()
                    + "\n\nDescription: "
                    + task.getDescription()
                    + "\n\nAssigned To: "
                    + getAssigneeName(task.getAssignedTo())
                    + "\nPriority: " + task.getPriority()
                    + "\nStart Date: " + task.getStartDate()
                    + "\nOriginal Deadline: "
                    + task.getOriginalDueDate()
                    + "\nCurrent Deadline: "
                    + task.getDueDate()
                    + "\nStatus: " + task.getStatus()
                    + "\nProgress: " + task.getProgress() + "%"
                    + "\nWeight: " + task.getWeight()
                    + "\nCondition: "
                    + taskService.getTaskCondition(task)
                    + "\nCompleted At: "
                    + (task.getCompletedAt() == null
                            ? "-"
                            : task.getCompletedAt())
                    + "\n\nDEADLINE STATISTICS\n"
                    + getDeadlineDetails(task);

            JTextArea detailsArea =
                    new JTextArea(details, 20, 40);

            detailsArea.setEditable(false);
            detailsArea.setLineWrap(true);
            detailsArea.setWrapStyleWord(true);

            detailsArea.setFont(
                    new Font(
                            UITheme.FONT_FAMILY,
                            Font.PLAIN, 14));

            detailsArea.setBackground(UITheme.WHITE);

            detailsArea.setCaretPosition(0);

            JOptionPane.showMessageDialog(
                    this,
                    new JScrollPane(detailsArea),
                    "Task Details",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load task details.", true);
        }
    }

    // Retrieves deadline statistics for the selected task
    private String getDeadlineDetails(Task task)
            throws SQLException {

        int taskId = task.getTaskId();
        int userId = user.getUserId();

        int totalExtensions =
                deadlineService.getExtensionCount(
                        taskId, userId);

        int memberExtensions =
                deadlineService.getMemberExtensionCount(
                        taskId, userId);

        int violations =
                deadlineService.getViolationCount(
                        taskId, userId);

        String accountability =
                deadlineService.getAccountabilityStatus(
                        taskId, userId);

        return "Total Extensions: " + totalExtensions
                + "\nCurrent Assignee Extensions: "
                + memberExtensions
                + "\nRecorded Missed Deadlines: "
                + violations
                + "\nAccountability: "
                + accountability;
    }

    // Opens the task editing form
    private void editTask() {

        Task task = getSelectedTask();

        if (task != null
                && canManage
                && loadSuccessful) {

            openTaskForm(task);
        }
    }

    // Opens the deadline extension dialog
    private void openDeadlineDialog() {

        Task task = getSelectedTask();

        if (task == null
                || !extendDeadlineButton.isEnabled()) {

            return;
        }

        try {

            Task refreshedTask =
                    taskService.getTaskById(
                            task.getTaskId(),
                            user.getUserId());

            if ("Completed".equals(
                    refreshedTask.getStatus())) {

                refreshTasks(false);

                showMessage(
                        "Completed task deadlines cannot be extended.",
                        true);

                return;
            }

            Window owner =
                    SwingUtilities.getWindowAncestor(this);

            ExtendDeadlineDialog dialog =
                    new ExtendDeadlineDialog(
                            owner, user, refreshedTask);

            dialog.setVisible(true);

            refreshTasks(true);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load deadline details.", true);
        }
    }

    // Opens the deadline history dialog
    private void openDeadlineHistoryDialog() {

        Task task = getSelectedTask();

        if (task == null
                || !deadlineHistoryButton.isEnabled()) {

            return;
        }

        try {

            Task refreshedTask =
                    taskService.getTaskById(
                            task.getTaskId(),
                            user.getUserId());

            Window owner =
                    SwingUtilities.getWindowAncestor(this);

            DeadlineHistoryDialog dialog =
                    new DeadlineHistoryDialog(
                            owner, user, refreshedTask);

            dialog.setVisible(true);

            refreshTasks(false);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load deadline history.", true);
        }
    }

    // Opens the task assignment and reassignment dialog
    private void openAssignmentDialog() {

        Task task = getSelectedTask();

        if (task == null
                || !assignmentButton.isEnabled()) {

            return;
        }

        try {

            Task refreshedTask =
                    taskService.getTaskById(
                            task.getTaskId(),
                            user.getUserId());

            if ("Completed".equals(
                    refreshedTask.getStatus())) {

                refreshTasks(false);

                showMessage(
                        "Completed tasks cannot be reassigned.",
                        true);

                return;
            }

            Window owner =
                    SwingUtilities.getWindowAncestor(this);

            TaskAssignmentDialog dialog =
                    new TaskAssignmentDialog(
                            owner, user, refreshedTask);

            dialog.setVisible(true);

            refreshTasks(true);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load assignment details.", true);
        }
    }

    // Opens the dependency management dialog
    private void openDependencyDialog() {

        Task task = getSelectedTask();

        if (task == null || !loadSuccessful) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        boolean canManageDependencies =
                canManage
                && !"Completed".equals(task.getStatus());

        TaskDependencyDialog dialog =
                new TaskDependencyDialog(
                        owner,
                        user,
                        task,
                        canManageDependencies);

        dialog.setVisible(true);

        refreshTasks(false);
    }

    // Updates progress of the selected assigned task
    private void updateTaskProgress() {

        Task task = getSelectedTask();

        if (task == null || !loadSuccessful) {

            return;
        }

        JSpinner progressSpinner =
                new JSpinner(
                        new SpinnerNumberModel(
                                task.getProgress(),
                                0, 100, 1));

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.add(
                new JLabel("Enter task progress (0-100%):"),
                BorderLayout.NORTH);

        panel.add(
                progressSpinner, BorderLayout.CENTER);

        int choice = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Update Task Progress",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {

            return;
        }

        try {

            progressSpinner.commitEdit();

            int progress =
                    (Integer) progressSpinner.getValue();

            boolean updated =
                    taskService.updateTaskProgress(
                            task.getTaskId(),
                            user.getUserId(),
                            progress);

            if (updated) {

                refreshTasks(true);

            } else {

                showMessage(
                        "Unable to update task progress.",
                        true);
            }

        } catch (java.text.ParseException e) {

            showMessage(
                    "Enter a valid progress value.", true);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Database operation failed.", true);
        }
    }

    // Displays operation messages
    private void showMessage(String message, boolean error) {

        messageLabel.setText(message);

        messageLabel.setForeground(
                error
                        ? UITheme.ERROR
                        : UITheme.SECONDARY_TEXT);
    }
}