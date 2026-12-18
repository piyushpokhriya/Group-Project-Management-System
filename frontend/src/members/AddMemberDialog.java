package members;

import components.UITheme;
import model.Project;
import model.User;
import service.ProjectMemberService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

// Provides a form for adding registered users to a project
public class AddMemberDialog extends JDialog {

    private final User user;
    private final Project project;

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    private final JTextField emailField = new JTextField();

    private final JLabel messageLabel = new JLabel(" ");

    public AddMemberDialog(Window owner,
                           User user,
                           Project project) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.project = project;

        setTitle("Add Team Member");
        setSize(540, 430);
        setMinimumSize(new Dimension(520, 410));

        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        setLocationRelativeTo(owner);
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 20));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(25, 30, 25, 30));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);
        panel.add(createFormPanel(), BorderLayout.CENTER);
        panel.add(createActionPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays the heading and selected project
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel("Add Team Member");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));

        heading.setForeground(UITheme.TEXT);

        JLabel projectLabel = new JLabel(
                "Project: " + project.getProjectName());

        projectLabel.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(8));
        panel.add(projectLabel);

        return panel;
    }

    // Creates the email input field and instructions
    private JPanel createFormPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel emailLabel = new JLabel("Email Address");

        emailLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        emailLabel.setForeground(UITheme.TEXT);

        emailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        emailField.putClientProperty(
                "JTextField.placeholderText",
                "Enter registered email address");

        emailField.setPreferredSize(
                new Dimension(440, 42));

        emailField.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 42));

        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel instruction = new JLabel(
                "<html>The user must have a registered GPMS account."
                + "<br>The user will be added with the Member role."
                + "</html>");

        instruction.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        instruction.setForeground(UITheme.SECONDARY_TEXT);

        instruction.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(emailLabel);
        panel.add(Box.createVerticalStrut(8));
        panel.add(emailField);
        panel.add(Box.createVerticalStrut(12));
        panel.add(instruction);

        return panel;
    }

    // Creates the dialog buttons and feedback message
    private JPanel createActionPanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 12));

        panel.setOpaque(false);

        messageLabel.setForeground(UITheme.ERROR);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0));

        buttons.setOpaque(false);

        JButton cancelButton = new JButton("Cancel");

        JButton addButton = new JButton("Add Member");

        UITheme.styleSecondaryButton(cancelButton);
        UITheme.stylePrimaryButton(addButton);

        cancelButton.setPreferredSize(
                new Dimension(110, 42));

        addButton.setPreferredSize(
                new Dimension(150, 42));

        cancelButton.addActionListener(e -> dispose());

        addButton.addActionListener(e -> handleAddMember());

        buttons.add(cancelButton);
        buttons.add(addButton);

        panel.add(messageLabel, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(addButton);

        return panel;
    }

    // Adds or reactivates a project member
    private void handleAddMember() {

        String email = emailField.getText().trim();

        messageLabel.setText(" ");

        try {

            boolean added = memberService.addMember(
                    project.getProjectId(),
                    email,
                    user.getUserId());

            if (added) {

                JOptionPane.showMessageDialog(
                        this,
                        "Team member added successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE
                );

                dispose();

            } else {

                messageLabel.setText(
                        "Unable to add team member.");
            }

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            messageLabel.setText(
                    "Database operation failed.");
        }
    }
}