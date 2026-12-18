package tasks;

import components.UITheme;
import model.Task;
import model.User;
import service.TaskDeadlineService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// Displays and manages task deadline extensions
public class ExtendDeadlineDialog extends JDialog {

    private final User user;
    private final Task task;

    private final TaskDeadlineService deadlineService =
            new TaskDeadlineService();

    private final JTextField deadlineField =
            new JTextField();

    private final JTextArea reasonArea =
            new JTextArea(4, 25);

    private final JLabel statisticsLabel =
            new JLabel(" ");

    private final JLabel messageLabel =
            new JLabel(" ");

    private final JButton extendButton =
            new JButton("Extend Deadline");

    public ExtendDeadlineDialog(
            Window owner, User user, Task task) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.task = task;

        setTitle("Extend Deadline");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        setSize(580, 560);

        setLocationRelativeTo(owner);

        loadDeadlineDetails();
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

    // Displays task identification
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel("Extend Deadline");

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

    // Creates deadline details and extension fields
    private JPanel createFormPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setBackground(UITheme.WHITE);

        addFormField(
                panel,
                "Original Deadline",
                new JLabel(task.getOriginalDueDate().toString()));

        addFormField(
                panel,
                "Current Deadline",
                new JLabel(task.getDueDate().toString()));

        statisticsLabel.setForeground(
                UITheme.SECONDARY_TEXT);

        addFormField(
                panel,
                "Deadline Statistics",
                statisticsLabel);

        deadlineField.setPreferredSize(
                new Dimension(300, 38));

        LocalDate suggestedDate =
                task.getDueDate().plusDays(1);

        if (suggestedDate.isBefore(LocalDate.now())) {

            suggestedDate = LocalDate.now();
        }

        deadlineField.setText(suggestedDate.toString());

        addFormField(
                panel,
                "New Deadline (YYYY-MM-DD)",
                deadlineField);

        reasonArea.setLineWrap(true);

        reasonArea.setWrapStyleWord(true);

        JScrollPane reasonScroll =
                new JScrollPane(reasonArea);

        reasonScroll.setPreferredSize(
                new Dimension(300, 100));

        addFormField(
                panel,
                "Reason for Extension",
                reasonScroll);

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

    // Creates reusable action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton cancelButton = new JButton("Cancel");

        UITheme.stylePrimaryButton(extendButton);

        UITheme.styleSecondaryButton(cancelButton);

        extendButton.addActionListener(
                e -> extendDeadline());

        cancelButton.addActionListener(
                e -> dispose());

        JPanel buttons = UITheme.createButtonPanel(
                extendButton,
                cancelButton);

        messageLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    // Loads existing deadline statistics
    private void loadDeadlineDetails() {

        extendButton.setEnabled(false);

        try {

            int totalExtensions =
                    deadlineService.getExtensionCount(
                            task.getTaskId(),
                            user.getUserId());

            int memberExtensions =
                    deadlineService.getMemberExtensionCount(
                            task.getTaskId(),
                            user.getUserId());

            int violations =
                    deadlineService.getViolationCount(
                            task.getTaskId(),
                            user.getUserId());

            statisticsLabel.setText(
                    "<html>Total extensions: "
                    + totalExtensions
                    + "<br>Current assignee extensions: "
                    + memberExtensions
                    + "<br>Recorded missed deadlines: "
                    + violations
                    + "</html>");

            extendButton.setEnabled(true);

        } catch (SQLException | IllegalArgumentException e) {

            statisticsLabel.setText(
                    "Statistics unavailable.");

            showMessage(
                    "Unable to load deadline details.");
        }
    }

    // Validates input and submits the deadline extension
    private void extendDeadline() {

        try {

            LocalDate newDueDate = LocalDate.parse(
                    deadlineField.getText().trim());

            String reason =
                    reasonArea.getText().trim();

            if (reason.isEmpty()) {

                showMessage(
                        "Please enter an extension reason.");

                return;
            }

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Extend deadline from "
                    + task.getDueDate()
                    + " to "
                    + newDueDate
                    + "?",
                    "Confirm Deadline Extension",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (choice != JOptionPane.YES_OPTION) {

                return;
            }

            boolean extended =
                    deadlineService.extendDeadline(
                            task.getTaskId(),
                            user.getUserId(),
                            newDueDate,
                            reason);

            if (extended) {

                JOptionPane.showMessageDialog(
                        this,
                        "Deadline extended successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } else {

                showMessage(
                        "Unable to extend deadline.");
            }

        } catch (DateTimeParseException e) {

            showMessage(
                    "Enter a valid date in YYYY-MM-DD format.");

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage());

        } catch (SQLException e) {

            showMessage(
                    "Database operation failed.");
        }
    }

    // Displays validation and operation errors
    private void showMessage(String message) {

        messageLabel.setText(message);

        messageLabel.setForeground(UITheme.ERROR);
    }
}