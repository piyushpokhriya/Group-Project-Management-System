package projects;

import components.UITheme;
import model.Project;
import model.User;
import service.ProjectService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// Provides a reusable form for creating and editing projects
public class ProjectFormDialog extends JDialog {

    private final User user;
    private final Project project;

    private final ProjectService projectService =
            new ProjectService();

    private final JTextField nameField = new JTextField();

    private final JTextArea descriptionArea =
            new JTextArea(4, 25);

    private final JTextField startDateField = new JTextField();
    private final JTextField dueDateField = new JTextField();

    private final JLabel messageLabel = new JLabel(" ");

    public ProjectFormDialog(Window owner,
                             User user,
                             Project project) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.project = project;

        setTitle(project == null
                ? "Create Project" : "Edit Project");

        setSize(580, 620);
        setMinimumSize(new Dimension(540, 600));

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        loadProjectDetails();

        setLocationRelativeTo(owner);
    }

    // Creates the main project form
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 20));

        panel.setBackground(UITheme.WHITE);
        panel.setBorder(new EmptyBorder(25, 30, 25, 30));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);
        panel.add(createFormPanel(), BorderLayout.CENTER);
        panel.add(createActionPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays the appropriate form heading
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel(
                project == null
                        ? "Create New Project"
                        : "Edit Project Details");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Enter the project information below.");

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(8));
        panel.add(subtitle);

        return panel;
    }

    // Creates the project input fields
    private JPanel createFormPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        nameField.putClientProperty(
                "JTextField.placeholderText",
                "Enter project name");

        startDateField.putClientProperty(
                "JTextField.placeholderText",
                "YYYY-MM-DD");

        dueDateField.putClientProperty(
                "JTextField.placeholderText",
                "YYYY-MM-DD");

        addFormField(panel, "Project Name *", nameField, 42);

        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        descriptionArea.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 14));

        descriptionArea.setBorder(
                new EmptyBorder(8, 8, 8, 8));

        JScrollPane descriptionScroll =
                new JScrollPane(descriptionArea);

        addFormField(panel,
                "Description",
                descriptionScroll,
                100);

        addFormField(panel,
                "Start Date *",
                startDateField,
                42);

        addFormField(panel,
                "Deadline *",
                dueDateField,
                42);

        JLabel dateHint = new JLabel(
                "Date format: YYYY-MM-DD (e.g. 2026-12-25)");

        dateHint.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        dateHint.setForeground(UITheme.SECONDARY_TEXT);
        dateHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(dateHint);

        return panel;
    }

    // Adds a labeled input component to the form
    private void addFormField(JPanel panel,
                              String label,
                              JComponent component,
                              int height) {

        JLabel fieldLabel = new JLabel(label);

        fieldLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        fieldLabel.setForeground(UITheme.TEXT);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setAlignmentX(Component.LEFT_ALIGNMENT);

        component.setPreferredSize(
                new Dimension(480, height));

        component.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, height));

        panel.add(fieldLabel);
        panel.add(Box.createVerticalStrut(8));
        panel.add(component);
        panel.add(Box.createVerticalStrut(16));
    }

    // Creates the save and cancel buttons
    private JPanel createActionPanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 12));

        panel.setOpaque(false);

        messageLabel.setForeground(UITheme.ERROR);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0));

        buttons.setOpaque(false);

        JButton cancelButton = new JButton("Cancel");

        JButton saveButton = new JButton(
                project == null
                        ? "Create Project"
                        : "Save Changes");

        UITheme.styleSecondaryButton(cancelButton);
        UITheme.stylePrimaryButton(saveButton);

        cancelButton.setPreferredSize(
                new Dimension(110, 42));

        saveButton.setPreferredSize(
                new Dimension(160, 42));

        cancelButton.addActionListener(e -> dispose());

        saveButton.addActionListener(e -> saveProject());

        buttons.add(cancelButton);
        buttons.add(saveButton);

        panel.add(messageLabel, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);

        return panel;
    }

    // Loads existing project details when editing
    private void loadProjectDetails() {

        if (project == null) {

            startDateField.setText(
                    LocalDate.now().toString());

            return;
        }

        nameField.setText(project.getProjectName());

        descriptionArea.setText(project.getDescription());

        startDateField.setText(
                project.getStartDate().toString());

        dueDateField.setText(
                project.getDueDate().toString());
    }

    // Validates input and saves the project
    private void saveProject() {

        messageLabel.setText(" ");

        String projectName = nameField.getText().trim();

        String description = descriptionArea.getText().trim();

        String startDateText = startDateField.getText().trim();

        String dueDateText = dueDateField.getText().trim();

        if (projectName.isEmpty()
                || startDateText.isEmpty()
                || dueDateText.isEmpty()) {

            messageLabel.setText(
                    "Please fill in all required fields.");

            return;
        }

        try {

            LocalDate startDate =
                    LocalDate.parse(startDateText);

            LocalDate dueDate =
                    LocalDate.parse(dueDateText);

            boolean saved;

            if (project == null) {

                saved = projectService.createProject(
                        projectName,
                        description,
                        user.getUserId(),
                        startDate,
                        dueDate
                );

            } else {

                saved = projectService.updateProject(
                        project.getProjectId(),
                        projectName,
                        description,
                        startDate,
                        dueDate,
                        user.getUserId()
                );
            }

            if (saved) {

                JOptionPane.showMessageDialog(
                        this,
                        project == null
                                ? "Project created successfully!"
                                : "Project updated successfully!",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE
                );

                dispose();

            } else {

                messageLabel.setText(
                        "Unable to save project.");
            }

        } catch (DateTimeParseException e) {

            messageLabel.setText(
                    "Enter valid dates in YYYY-MM-DD format.");

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            messageLabel.setText(
                    "Database operation failed.");
        }
    }
}