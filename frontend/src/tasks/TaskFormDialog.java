package tasks;

import components.UITheme;
import model.Project;
import model.ProjectMember;
import model.Task;
import model.User;
import service.ProjectMemberService;
import service.TaskService;
import service.TaskAssignmentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

// Provides a common form for creating and editing tasks
public class TaskFormDialog extends JDialog {

    private final User user;
    private final Project project;
    private final Task task;

    private final TaskService taskService =
            new TaskService();

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    private final TaskAssignmentService assignmentService =
            new TaskAssignmentService();

    private final JTextField nameField =
            new JTextField();

    private final JTextArea descriptionArea =
            new JTextArea(2, 25);

    private final JComboBox<ProjectMember> assigneeBox =
            new JComboBox<>();

    private final JComboBox<String> priorityBox =
            new JComboBox<>(new String[]{
                    "Low", "Medium", "High"
            });

    private final JTextField startDateField =
            new JTextField();

    private final JTextField dueDateField =
            new JTextField();

    private final JSpinner weightSpinner =
            new JSpinner(
                    new SpinnerNumberModel(1, 1, 10, 1));

    private final JLabel messageLabel = new JLabel(" ");

    private boolean membersLoaded = false;

    public TaskFormDialog(Window owner,
                          User user,
                          Project project,
                          Task task) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.project = project;
        this.task = task;

        setTitle(task == null
                ? "Create Task" : "Edit Task");

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        loadMembers();
        loadTaskDetails();

        configureDialogSize();

        setLocationRelativeTo(owner);
    }

    // Adjusts dialog size according to available screen space
    private void configureDialogSize() {

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        int width = Math.min(620, screen.width - 40);

        int height = Math.min(640, screen.height - 40);

        setSize(width, height);

        setMinimumSize(new Dimension(
                Math.min(500, width),
                Math.min(480, height)));
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 12));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(18, 25, 18, 25));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);

        JPanel formContainer = new JPanel(
                new BorderLayout());

        formContainer.setOpaque(false);

        formContainer.add(
                createFormPanel(), BorderLayout.NORTH);

        JScrollPane scrollPane =
                new JScrollPane(formContainer);

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar()
                .setUnitIncrement(16);

        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        panel.add(createActionPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays the form heading and project name
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel(
                task == null
                        ? "Create New Task"
                        : "Edit Task Details");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Project: " + project.getProjectName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading);

        panel.add(Box.createVerticalStrut(5));

        panel.add(subtitle);

        return panel;
    }

    // Creates task input fields
    private JPanel createFormPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        nameField.putClientProperty(
                "JTextField.placeholderText",
                "Enter task name");

        descriptionArea.setLineWrap(true);

        descriptionArea.setWrapStyleWord(true);

        startDateField.putClientProperty(
                "JTextField.placeholderText",
                "YYYY-MM-DD");

        dueDateField.putClientProperty(
                "JTextField.placeholderText",
                "YYYY-MM-DD");

        configureAssigneeBox();

        priorityBox.setSelectedItem("Medium");

        addFormField(
                panel, "Task Name", nameField, 34);

        addFormField(
                panel, "Description",
                new JScrollPane(descriptionArea), 60);

        panel.add(createFieldRow(
                "Assign To", assigneeBox,
                "Priority", priorityBox));

        panel.add(createFieldRow(
                "Start Date", startDateField,
                "Deadline", dueDateField));

        addHint(panel, "Date format: YYYY-MM-DD");

        panel.add(Box.createVerticalStrut(8));

        addFormField(
                panel, "Task Weight (1-10)",
                weightSpinner, 34);

        addHint(panel,
                "Higher weight means greater contribution "
                + "to project progress.");

        if (task != null) {

            panel.add(Box.createVerticalStrut(5));

            addHint(panel,
                    "Deadline and assignment are managed separately.");
        }

        return panel;
    }

    // Adds a labelled input field
    private void addFormField(JPanel panel,
                              String labelText,
                              JComponent component,
                              int height) {

        JLabel label = new JLabel(labelText);

        label.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        label.setForeground(UITheme.TEXT);

        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setPreferredSize(
                new Dimension(220, height));

        component.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, height));

        component.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(label);

        panel.add(Box.createVerticalStrut(5));

        panel.add(component);

        panel.add(Box.createVerticalStrut(8));
    }

    // Places two related fields in the same row
    private JPanel createFieldRow(String firstLabel,
                                  JComponent firstField,
                                  String secondLabel,
                                  JComponent secondField) {

        JPanel row = new JPanel(
                new GridLayout(1, 2, 12, 0));

        row.setOpaque(false);

        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel firstPanel = new JPanel();

        firstPanel.setLayout(
                new BoxLayout(firstPanel, BoxLayout.Y_AXIS));

        firstPanel.setOpaque(false);

        JPanel secondPanel = new JPanel();

        secondPanel.setLayout(
                new BoxLayout(secondPanel, BoxLayout.Y_AXIS));

        secondPanel.setOpaque(false);

        addFormField(
                firstPanel, firstLabel, firstField, 34);

        addFormField(
                secondPanel, secondLabel, secondField, 34);

        row.add(firstPanel);

        row.add(secondPanel);

        row.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                row.getPreferredSize().height));

        return row;
    }

    // Displays supporting instructions
    private void addHint(JPanel panel, String message) {

        JLabel hint = new JLabel(message);

        hint.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 11));

        hint.setForeground(UITheme.SECONDARY_TEXT);

        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(hint);
    }

    // Displays member names instead of object references
    private void configureAssigneeBox() {

        assigneeBox.setRenderer(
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

                        if (value instanceof ProjectMember member) {

                            setText(member.getFullName()
                                    + " (" + member.getRole() + ")");

                        } else {

                            setText("Unassigned");
                        }

                        return this;
                    }
                });
    }

    // Loads eligible members for creation and existing members for editing
    private void loadMembers() {

        membersLoaded = false;

        assigneeBox.removeAllItems();

        assigneeBox.addItem(null);

        try {

            List<ProjectMember> members;

            if (task == null) {

                members = assignmentService.getEligibleMembers(
                        project.getProjectId(),
                        user.getUserId());

            } else {

                members = memberService.getProjectMembers(
                        project.getProjectId(),
                        user.getUserId());
            }

            for (ProjectMember member : members) {

                if (task == null
                        || Integer.valueOf(member.getUserId())
                                .equals(task.getAssignedTo())) {

                    assigneeBox.addItem(member);
                }
            }

            membersLoaded = true;

        } catch (SQLException | IllegalArgumentException e) {

            messageLabel.setText(
                    "Unable to load project members.");

            assigneeBox.setEnabled(false);
        }
    }

    // Loads existing task details or default values
    private void loadTaskDetails() {

        if (task == null) {

            LocalDate startDate = LocalDate.now();

            if (startDate.isBefore(project.getStartDate())) {

                startDate = project.getStartDate();
            }

            if (startDate.isAfter(project.getDueDate())) {

                startDate = project.getDueDate();
            }

            startDateField.setText(startDate.toString());

            dueDateField.setText(
                    project.getDueDate().toString());

            return;
        }

        nameField.setText(task.getTaskName());

        descriptionArea.setText(task.getDescription());

        priorityBox.setSelectedItem(task.getPriority());

        startDateField.setText(
                task.getStartDate().toString());

        dueDateField.setText(
                task.getDueDate().toString());

        weightSpinner.setValue(task.getWeight());

        for (int i = 0; i < assigneeBox.getItemCount(); i++) {

            ProjectMember member = assigneeBox.getItemAt(i);

            if (member != null
                    && Integer.valueOf(member.getUserId())
                            .equals(task.getAssignedTo())) {

                assigneeBox.setSelectedIndex(i);

                break;
            }
        }

        assigneeBox.setEnabled(false);

        dueDateField.setEditable(false);
    }

    // Creates fixed save and cancel buttons
    private JPanel createActionPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 6));

        panel.setOpaque(false);

        messageLabel.setForeground(UITheme.ERROR);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0));

        buttons.setOpaque(false);

        JButton cancelButton = new JButton("Cancel");

        JButton saveButton = new JButton(
                task == null
                        ? "Create Task" : "Save Changes");

        UITheme.styleSecondaryButton(cancelButton);

        UITheme.stylePrimaryButton(saveButton);

        cancelButton.setPreferredSize(
                new Dimension(110, 38));

        saveButton.setPreferredSize(
                new Dimension(160, 38));

        cancelButton.addActionListener(e -> dispose());

        saveButton.addActionListener(e -> saveTask());

        buttons.add(cancelButton);

        buttons.add(saveButton);

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);

        return panel;
    }

    // Validates and saves the task through the service layer
    private void saveTask() {

        messageLabel.setText(" ");

        try {

            if (task == null && !membersLoaded) {

                throw new IllegalArgumentException(
                        "Project members could not be loaded.");
            }

            String taskName = nameField.getText().trim();

            String description =
                    descriptionArea.getText().trim();

            String priority =
                    (String) priorityBox.getSelectedItem();

            LocalDate startDate = LocalDate.parse(
                    startDateField.getText().trim());

            LocalDate dueDate = LocalDate.parse(
                    dueDateField.getText().trim());

            weightSpinner.commitEdit();

            int weight = (Integer) weightSpinner.getValue();

            ProjectMember selectedMember =
                    (ProjectMember) assigneeBox.getSelectedItem();

            Integer assignedTo = selectedMember == null
                    ? null
                    : selectedMember.getUserId();

            boolean saved;

            if (task == null) {

                saved = taskService.createTask(
                        project.getProjectId(),
                        taskName,
                        description,
                        assignedTo,
                        user.getUserId(),
                        priority,
                        startDate,
                        dueDate,
                        weight);

            } else {

                saved = taskService.updateTask(
                        task.getTaskId(),
                        taskName,
                        description,
                        priority,
                        startDate,
                        weight,
                        user.getUserId());
            }

            if (saved) {

                JOptionPane.showMessageDialog(
                        this,
                        task == null
                                ? "Task created successfully."
                                : "Task updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } else {

                messageLabel.setText(
                        "Unable to save task.");
            }

        } catch (DateTimeParseException e) {

            messageLabel.setText(
                    "Enter valid dates in YYYY-MM-DD format.");

        } catch (java.text.ParseException e) {

            messageLabel.setText(
                    "Enter a valid task weight between 1 and 10.");

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            messageLabel.setText(
                    "Database operation failed.");
        }
    }
}