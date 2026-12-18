package tasks;

import components.UITheme;
import model.Task;
import model.User;
import model.ProjectMember;
import service.TaskAssignmentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;

// Displays task assignment and reassignment controls
public class TaskAssignmentDialog extends JDialog {

    private final User user;
    private final Task task;

    private final TaskAssignmentService assignmentService =
            new TaskAssignmentService();

    private final JComboBox<ProjectMember> memberComboBox =
            new JComboBox<>();

    private final JTextArea reasonArea =
            new JTextArea(4, 25);

    private final JLabel messageLabel =
            new JLabel(" ");

    private final JButton saveButton =
            new JButton("Save Assignment");

    public TaskAssignmentDialog(
            Window owner, User user, Task task) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.task = task;

        setTitle("Assign / Reassign Task");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        setSize(580, 540);

        setLocationRelativeTo(owner);

        loadAvailableMembers();
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 15));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(20, 25, 20, 25));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);

        JScrollPane scrollPane =
                new JScrollPane(createFormPanel());

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar()
                .setUnitIncrement(16);

        panel.add(scrollPane, BorderLayout.CENTER);

        panel.add(createBottomPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays the task name and number
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel("Assign / Reassign Task");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Task #" + task.getTaskNumber()
                + " - " + task.getTaskName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);

        return panel;
    }

    // Creates assignment details and input fields
    private JPanel createFormPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setBackground(UITheme.WHITE);

        addFormField(
                panel,
                "Current Assignment",
                new JLabel(task.getAssignedTo() == null
                        ? "Unassigned"
                        : "Assigned"));

        addFormField(
                panel,
                "Current Progress",
                new JLabel(task.getProgress() + "%"));

        addFormField(
                panel,
                "Current Deadline",
                new JLabel(task.getDueDate().toString()));

        configureMemberComboBox();

        memberComboBox.setPreferredSize(
                new Dimension(300, 38));

        addFormField(
                panel,
                "New Assignee",
                memberComboBox);

        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        JScrollPane reasonScroll =
                new JScrollPane(reasonArea);

        reasonScroll.setPreferredSize(
                new Dimension(300, 90));

        addFormField(
                panel,
                "Reason for Assignment Change",
                reasonScroll);

        JLabel instruction = new JLabel(
                "<html>Select Unassigned to withdraw a task."
                + "<br>Existing task progress will be preserved."
                + "</html>");

        instruction.setForeground(UITheme.SECONDARY_TEXT);

        instruction.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(instruction);

        return panel;
    }

    // Reuses the same layout for form fields
    private void addFormField(
            JPanel panel,
            String title,
            JComponent component) {

        JLabel label = new JLabel(title);

        label.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        label.setForeground(UITheme.TEXT);

        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        component.getPreferredSize().height));

        panel.add(label);
        panel.add(Box.createVerticalStrut(5));
        panel.add(component);
        panel.add(Box.createVerticalStrut(15));
    }

    // Displays project-specific member numbers and names
    private void configureMemberComboBox() {

        memberComboBox.setRenderer(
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

                            setText(
                                    "#" + member.getMemberNumber()
                                    + " - " + member.getFullName()
                                    + " (" + member.getRole() + ")");

                        } else {

                            setText("Unassigned");
                        }

                        return this;
                    }
                });
    }

    // Creates assignment action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton cancelButton = new JButton("Cancel");

        UITheme.stylePrimaryButton(saveButton);
        UITheme.styleSecondaryButton(cancelButton);

        saveButton.addActionListener(
                e -> saveAssignment());

        cancelButton.addActionListener(
                e -> dispose());

        messageLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(
                UITheme.createButtonPanel(
                        saveButton, cancelButton),
                BorderLayout.SOUTH);

        return panel;
    }

    // Loads eligible project members
    private void loadAvailableMembers() {

        saveButton.setEnabled(false);

        try {

            List<ProjectMember> members =
                    assignmentService.getAvailableMembers(
                            task.getTaskId(),
                            user.getUserId());

            memberComboBox.removeAllItems();

            if (task.getAssignedTo() != null) {

                memberComboBox.addItem(null);
            }

            for (ProjectMember member : members) {

                memberComboBox.addItem(member);
            }

            if (task.getDueDate().isBefore(LocalDate.now())) {

                showMessage(
                        "Extend the expired deadline first.");

                return;
            }

            if (memberComboBox.getItemCount() == 0) {

                showMessage(
                        "No eligible members available.");

                return;
            }

            memberComboBox.setSelectedIndex(0);

            saveButton.setEnabled(true);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage());

        } catch (SQLException e) {

            showMessage(
                    "Unable to load project members.");
        }
    }

    // Validates and saves the assignment change
    private void saveAssignment() {

        if (!saveButton.isEnabled()
                || memberComboBox.getItemCount() == 0) {

            return;
        }

        ProjectMember selectedMember =
                (ProjectMember) memberComboBox.getSelectedItem();

        Integer newAssignee = selectedMember == null
                ? null
                : selectedMember.getUserId();

        String reason = reasonArea.getText().trim();

        if (reason.isEmpty()) {

            showMessage(
                    "Please enter an assignment reason.");

            return;
        }

        String confirmation;

        if (newAssignee == null) {

            confirmation =
                    "Withdraw this task from its current assignee?";

        } else {

            confirmation =
                    "Assign this task to "
                    + selectedMember.getFullName() + "?";
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                confirmation,
                "Confirm Assignment",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {

            return;
        }

        try {

            boolean updated =
                    assignmentService.assignTask(
                            task.getTaskId(),
                            newAssignee,
                            user.getUserId(),
                            reason);

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        newAssignee == null
                                ? "Task withdrawn successfully."
                                : "Task assignment updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } else {

                showMessage(
                        "Unable to update task assignment.");
            }

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage());

        } catch (SQLException e) {

            showMessage("Database operation failed.");
        }
    }

    // Displays validation and operation errors
    private void showMessage(String message) {

        messageLabel.setText(message);
        messageLabel.setForeground(UITheme.ERROR);
    }
}