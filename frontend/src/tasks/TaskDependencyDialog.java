package tasks;

import components.UITheme;
import components.RefreshUtil;
import model.Task;
import model.User;
import service.TaskService;
import service.TaskDependencyService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Displays and manages prerequisite tasks
public class TaskDependencyDialog extends JDialog {

    private final User user;
    private final Task task;
    private final boolean canManage;

    private final TaskService taskService =
            new TaskService();

    private final TaskDependencyService dependencyService =
            new TaskDependencyService();

    private List<Task> dependencies = new ArrayList<>();

    private Task currentTask;

    private String currentCondition = "-";

    private boolean dataLoaded = false;

    private final JComboBox<Task> taskComboBox =
            new JComboBox<>();

    private final JButton addButton =
            new JButton("Add Dependency");

    private final JButton removeButton =
            new JButton("Remove Dependency");

    private final JLabel conditionLabel =
            new JLabel(" ");

    private final JLabel messageLabel =
            new JLabel(" ");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Task No.",
                            "Prerequisite Task",
                            "Status"
                    }, 0) {

                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }

                @Override
                public Class<?> getColumnClass(int column) {

                    return column == 0
                            ? Integer.class
                            : String.class;
                }
            };

    private final JTable dependencyTable =
            new JTable(tableModel);

    public TaskDependencyDialog(Window owner,
                                User user,
                                Task task,
                                boolean canManage) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.task = task;
        this.currentTask = task;
        this.canManage = canManage;

        setTitle("Task Dependencies");

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(720, screen.width - 40),
                Math.min(540, screen.height - 40));

        setLocationRelativeTo(owner);

        refreshDependencies(false);
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 15));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(20, 25, 20, 25));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);

        panel.add(createTablePanel(), BorderLayout.CENTER);

        panel.add(createBottomPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Creates the heading and project-specific task identification
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 15));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("Task Dependencies");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Task #" + task.getTaskNumber()
                + " - " + task.getTaskName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);

        headingPanel.add(Box.createVerticalStrut(5));

        headingPanel.add(subtitle);

        panel.add(headingPanel, BorderLayout.NORTH);

        if (canManage) {

            panel.add(
                    createSelectionPanel(), BorderLayout.CENTER);
        }

        return panel;
    }

    // Creates prerequisite selection controls
    private JPanel createSelectionPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 8));

        panel.setOpaque(false);

        JLabel label = new JLabel(
                "Select Prerequisite Task");

        label.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        configureTaskComboBox();

        taskComboBox.setPreferredSize(
                new Dimension(300, 38));

        UITheme.stylePrimaryButton(addButton);

        addButton.addActionListener(
                e -> addDependency());

        taskComboBox.addActionListener(
                e -> updateActionButtons());

        JPanel controls = new JPanel(
                new BorderLayout(10, 0));

        controls.setOpaque(false);

        controls.add(
                taskComboBox, BorderLayout.CENTER);

        controls.add(
                addButton, BorderLayout.EAST);

        JLabel hint = new JLabel(
                "The current task depends on the selected task.");

        hint.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        hint.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(label, BorderLayout.NORTH);

        panel.add(controls, BorderLayout.CENTER);

        panel.add(hint, BorderLayout.SOUTH);

        return panel;
    }

    // Displays project-specific task numbers, names and status
    private void configureTaskComboBox() {

        taskComboBox.setRenderer(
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

                        if (value instanceof Task selectedTask) {

                            setText(
                                    "#" + selectedTask.getTaskNumber()
                                    + " - "
                                    + selectedTask.getTaskName()
                                    + " ("
                                    + selectedTask.getStatus()
                                    + ")");

                        } else {

                            setText("No available tasks");
                        }

                        return this;
                    }
                });
    }

    // Creates the read-only dependency table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 8));

        panel.setOpaque(false);

        JLabel heading = new JLabel(
                "Existing Dependencies");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        dependencyTable.setRowHeight(38);

        dependencyTable.setBackground(UITheme.WHITE);

        dependencyTable.setForeground(UITheme.TEXT);

        dependencyTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        dependencyTable.setFillsViewportHeight(true);

        dependencyTable.setAutoCreateRowSorter(true);

        dependencyTable.setShowVerticalLines(false);

        dependencyTable.setShowHorizontalLines(true);

        dependencyTable.setGridColor(UITheme.BORDER);

        dependencyTable.getTableHeader()
                .setReorderingAllowed(false);

        dependencyTable.getTableHeader().setPreferredSize(
                new Dimension(0, 36));

        dependencyTable.getColumnModel()
                .getColumn(0).setPreferredWidth(75);

        dependencyTable.getColumnModel()
                .getColumn(1).setPreferredWidth(330);

        dependencyTable.getColumnModel()
                .getColumn(2).setPreferredWidth(120);

        dependencyTable.getSelectionModel()
                .addListSelectionListener(
                        e -> updateActionButtons());

        JScrollPane scrollPane =
                new JScrollPane(dependencyTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(heading, BorderLayout.NORTH);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Creates condition labels and reusable action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JPanel labels = new JPanel();

        labels.setLayout(
                new BoxLayout(labels, BoxLayout.Y_AXIS));

        labels.setOpaque(false);

        conditionLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        messageLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        labels.add(conditionLabel);

        labels.add(Box.createVerticalStrut(5));

        labels.add(messageLabel);

        JButton refreshButton = new JButton("Refresh");

        JButton closeButton = new JButton("Close");

        UITheme.styleDangerButton(removeButton);

        UITheme.styleSecondaryButton(refreshButton);

        UITheme.styleSecondaryButton(closeButton);

        removeButton.addActionListener(
                e -> removeDependency());

        refreshButton.addActionListener(
                e -> refreshDependencies(true));

        closeButton.addActionListener(e -> dispose());

        JPanel buttons;

        if (canManage) {

            buttons = UITheme.createButtonPanel(
                    removeButton,
                    refreshButton,
                    closeButton);

        } else {

            buttons = UITheme.createButtonPanel(
                    refreshButton,
                    closeButton);
        }

        panel.add(labels, BorderLayout.NORTH);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    // Creates a snapshot for detecting dependency changes
    private Map<Integer, String> createSnapshot(
            List<Task> taskList) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (Task dependency : taskList) {

            String details =
                    dependency.getTaskNumber()
                    + "|" + dependency.getTaskName()
                    + "|" + dependency.getStatus()
                    + "|" + dependency.getProgress();

            snapshot.put(
                    dependency.getTaskId(), details);
        }

        return snapshot;
    }

    // Reloads dependencies and displays refresh feedback
    private void refreshDependencies(boolean manualRefresh) {

        Map<Integer, String> oldData =
                createSnapshot(dependencies);

        String oldCondition = currentCondition;

        boolean previouslyLoaded = dataLoaded;

        dataLoaded = false;

        updateActionButtons();

        try {

            Task refreshedTask = taskService.getTaskById(
                    task.getTaskId(),
                    user.getUserId());

            List<Task> newDependencies =
                    dependencyService.getDependencies(
                            task.getTaskId(),
                            user.getUserId());

            String newCondition =
                    taskService.getTaskCondition(refreshedTask);

            List<Task> availableTasks = new ArrayList<>();

            if (canManage
                    && "Pending".equals(refreshedTask.getStatus())
                    && refreshedTask.getProgress() == 0) {

                availableTasks =
                        loadAvailableTasks(newDependencies);
            }

            currentTask = refreshedTask;

            dependencies = newDependencies;

            currentCondition = newCondition;

            populateTable();

            taskComboBox.removeAllItems();

            for (Task availableTask : availableTasks) {

                taskComboBox.addItem(availableTask);
            }

            updateConditionLabel();

            dataLoaded = true;

            if (manualRefresh && previouslyLoaded) {

                String message =
                        RefreshUtil.getRefreshMessage(
                                oldData,
                                createSnapshot(dependencies));

                if (!oldCondition.equals(currentCondition)) {

                    message = message.replace(
                            "No changes found.",
                            "Task condition updated.");
                }

                showMessage(message, false);

            } else if (manualRefresh) {

                showMessage(
                        "Refreshed successfully. "
                        + dependencies.size()
                        + " prerequisite(s). | "
                        + RefreshUtil.getRefreshTime(),
                        false);

            } else {

                showMessage(
                        dependencies.size()
                        + " prerequisite task(s).", false);
            }

        } catch (SQLException | IllegalArgumentException e) {

            conditionLabel.setText(
                    "Current condition unavailable.");

            conditionLabel.setForeground(UITheme.ERROR);

            if (e instanceof IllegalArgumentException) {

                dependencies = new ArrayList<>();

                tableModel.setRowCount(0);

                taskComboBox.removeAllItems();
            }

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }

        updateActionButtons();
    }

    // Populates the table using project-specific task numbers
    private void populateTable() {

        tableModel.setRowCount(0);

        for (Task dependency : dependencies) {

            tableModel.addRow(new Object[]{
                    dependency.getTaskNumber(),
                    dependency.getTaskName(),
                    dependency.getStatus()
            });
        }
    }

    // Loads tasks that can be selected as prerequisites
    private List<Task> loadAvailableTasks(
            List<Task> existingDependencies)
            throws SQLException {

        List<Task> availableTasks = new ArrayList<>();

        List<Task> projectTasks = taskService.getTasks(
                task.getProjectId(),
                user.getUserId());

        for (Task projectTask : projectTasks) {

            if (projectTask.getTaskId()
                    == task.getTaskId()) {

                continue;
            }

            boolean alreadyAdded = false;

            for (Task dependency : existingDependencies) {

                if (dependency.getTaskId()
                        == projectTask.getTaskId()) {

                    alreadyAdded = true;

                    break;
                }
            }

            if (!alreadyAdded) {

                availableTasks.add(projectTask);
            }
        }

        return availableTasks;
    }

    // Displays the current task condition
    private void updateConditionLabel() {

        conditionLabel.setText(
                "Current condition: "
                + ("-".equals(currentCondition)
                        ? "Not blocked or overdue"
                        : currentCondition));

        if (currentCondition.contains("Overdue")) {

            conditionLabel.setForeground(UITheme.ERROR);

        } else if (currentCondition.contains("Blocked")) {

            conditionLabel.setForeground(UITheme.WARNING);

        } else {

            conditionLabel.setForeground(UITheme.SECONDARY_TEXT);
        }
    }

    // Enables actions according to task status and permissions
    private void updateActionButtons() {

        boolean incompleteTask =
                !"Completed".equals(currentTask.getStatus());

        boolean pendingTask =
                "Pending".equals(currentTask.getStatus())
                && currentTask.getProgress() == 0;

        addButton.setEnabled(
                dataLoaded
                && canManage
                && pendingTask
                && taskComboBox.getSelectedItem() != null);

        removeButton.setEnabled(
                dataLoaded
                && canManage
                && incompleteTask
                && dependencyTable.getSelectedRow() != -1);
    }

    // Adds the selected prerequisite task
    private void addDependency() {

        Task selectedTask =
                (Task) taskComboBox.getSelectedItem();

        if (selectedTask == null
                || !canManage
                || !dataLoaded) {

            return;
        }

        try {

            boolean added = dependencyService.addDependency(
                    task.getTaskId(),
                    selectedTask.getTaskId(),
                    user.getUserId());

            if (added) {

                refreshDependencies(false);

                if (dataLoaded) {

                    showMessage(
                            "Dependency added successfully.",
                            false);
                }

            } else {

                showMessage(
                        "Unable to add dependency.", true);
            }

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Database operation failed.", true);
        }
    }

    // Removes the selected prerequisite task
    private void removeDependency() {

        int selectedRow =
                dependencyTable.getSelectedRow();

        if (selectedRow == -1
                || !canManage
                || !dataLoaded) {

            return;
        }

        int modelRow =
                dependencyTable.convertRowIndexToModel(
                        selectedRow);

        Task dependency = dependencies.get(modelRow);

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove dependency on task #"
                        + dependency.getTaskNumber()
                        + " - "
                        + dependency.getTaskName() + "?",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {

            return;
        }

        try {

            boolean removed =
                    dependencyService.removeDependency(
                            task.getTaskId(),
                            dependency.getTaskId(),
                            user.getUserId());

            if (removed) {

                refreshDependencies(false);

                if (dataLoaded) {

                    showMessage(
                            "Dependency removed successfully.",
                            false);
                }

            } else {

                showMessage(
                        "Unable to remove dependency.", true);
            }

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
                        : UITheme.SUCCESS);
    }
}