package auth;

import components.UITheme;
import service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

// Displays the registration screen for new users
public class RegisterFrame extends JFrame {

    private final AuthService authService = new AuthService();

    private final JTextField nameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();

    private final JLabel messageLabel = new JLabel(" ");

    public RegisterFrame() {

        setTitle("GPMS - Registration");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new GridLayout(1, 2));

        mainPanel.add(AuthComponents.createBrandPanel());
        mainPanel.add(createRegisterPanel());

        setContentPane(mainPanel);

        configureWindowSize();

        setLocationRelativeTo(null);
    }

    // Adjusts the window size according to available screen space
    private void configureWindowSize() {

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(960, screen.width - 40),
                Math.min(760, screen.height - 40));

        setMinimumSize(new Dimension(
                Math.min(850, screen.width - 40),
                Math.min(550, screen.height - 40)));
    }

    // Creates the registration form
    private JPanel createRegisterPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.WHITE);
        panel.setBorder(new EmptyBorder(10, 0, 10, 0));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel heading = new JLabel("Create account");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 30));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel("Get started with your team projects.");
        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        form.add(heading);
        form.add(Box.createVerticalStrut(5));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(14));

        nameField.putClientProperty(
                "JTextField.placeholderText", "Enter your full name");

        emailField.putClientProperty(
                "JTextField.placeholderText", "Enter your email");

        passwordField.putClientProperty(
                "JTextField.placeholderText", "Minimum 8 characters");

        confirmPasswordField.putClientProperty(
                "JTextField.placeholderText", "Confirm your password");

        AuthComponents.addFormField(form, "Full Name", nameField);

        AuthComponents.addFormField(form, "Email Address", emailField);

        AuthComponents.addFormField(form, "Password", passwordField);

        // Displays live password strength below the password field
        PasswordStrength passwordStrength =
                new PasswordStrength(passwordField);

        form.add(passwordStrength);
        form.add(Box.createVerticalStrut(6));

        AuthComponents.addFormField(
                form, "Confirm Password", confirmPasswordField);

        JCheckBox showPassword = new JCheckBox("Show passwords");

        showPassword.setOpaque(false);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        char defaultEchoChar = passwordField.getEchoChar();

        showPassword.addActionListener(e -> {

            char echoChar = showPassword.isSelected()
                    ? (char) 0 : defaultEchoChar;

            passwordField.setEchoChar(echoChar);
            confirmPasswordField.setEchoChar(echoChar);
        });

        form.add(showPassword);
        form.add(Box.createVerticalStrut(8));

        JButton registerButton = new JButton("Create Account");

        UITheme.stylePrimaryButton(registerButton);

        registerButton.setPreferredSize(new Dimension(340, 44));

        registerButton.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 44));

        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        registerButton.addActionListener(e -> handleRegistration());

        form.add(registerButton);
        form.add(Box.createVerticalStrut(5));

        messageLabel.setForeground(UITheme.ERROR);
        form.add(messageLabel);

        // Calculates form height according to its content
        Dimension preferredSize = form.getPreferredSize();

        form.setPreferredSize(
                new Dimension(340, preferredSize.height));

        getRootPane().setDefaultButton(registerButton);

        panel.add(form);

        // Keeps the registration form accessible on smaller screens
        JScrollPane scrollPane = new JScrollPane(panel);

        scrollPane.setBorder(null);

        scrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel container = new JPanel(new BorderLayout());

        container.setBackground(UITheme.WHITE);
        container.add(scrollPane, BorderLayout.CENTER);

        container.add(createLoginFooter(), BorderLayout.SOUTH);

        return container;
    }

    // Keeps the sign-in link visible below the registration form
    private JPanel createLoginFooter() {

        JPanel footer = new JPanel(new GridBagLayout());

        footer.setBackground(UITheme.WHITE);

        footer.setBorder(new EmptyBorder(5, 0, 12, 0));

        JButton loginButton = new JButton(
                "Already have an account? Sign in");

        loginButton.setContentAreaFilled(false);
        loginButton.setBorder(new EmptyBorder(5, 0, 5, 0));
        loginButton.setForeground(UITheme.PRIMARY);

        loginButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        loginButton.addActionListener(e -> openLoginScreen());

        footer.add(loginButton);

        return footer;
    }

    // Validates and registers a new user
    private void handleRegistration() {

        String fullName = nameField.getText();
        String email = emailField.getText();

        String password = new String(passwordField.getPassword());

        String confirmPassword =
                new String(confirmPasswordField.getPassword());

        messageLabel.setText(" ");

        try {

            boolean registered = authService.register(
                    fullName,
                    email,
                    password,
                    confirmPassword
            );

            if (registered) {

                JOptionPane.showMessageDialog(this,
                        "Account created successfully! Please sign in.",
                        "Registration Successful",
                        JOptionPane.INFORMATION_MESSAGE);

                openLoginScreen();

            } else {

                messageLabel.setForeground(UITheme.ERROR);
                messageLabel.setText("Unable to create account.");
            }

        } catch (IllegalArgumentException e) {

            messageLabel.setForeground(UITheme.ERROR);
            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            messageLabel.setForeground(UITheme.ERROR);
            messageLabel.setText("Unable to connect to the database.");
        }
    }

    // Opens the login screen and closes registration
    private void openLoginScreen() {

        LoginFrame loginFrame = new LoginFrame();
        loginFrame.setVisible(true);

        dispose();
    }
}