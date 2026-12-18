package auth;

import components.UITheme;
import dashboard.DashboardFrame;
import service.AuthService;
import model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

// Displays the login screen and handles user authentication
public class LoginFrame extends JFrame {

    private final AuthService authService = new AuthService();

    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel messageLabel = new JLabel(" ");

    public LoginFrame() {

        setTitle("GPMS - Login");
        setSize(960, 600);
        setMinimumSize(new Dimension(850, 550));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new GridLayout(1, 2));

        mainPanel.add(AuthComponents.createBrandPanel());
        mainPanel.add(createLoginPanel());

        setContentPane(mainPanel);
    }

    // Creates the login form
    private JPanel createLoginPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.WHITE);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel heading = new JLabel("Welcome back");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 30));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel("Sign in to manage your projects.");
        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        form.add(heading);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(32));

        emailField.putClientProperty(
                "JTextField.placeholderText", "Enter your email");

        passwordField.putClientProperty(
                "JTextField.placeholderText", "Enter your password");

        AuthComponents.addFormField(form, "Email Address", emailField);

        AuthComponents.addFormField(form, "Password", passwordField);

        JCheckBox showPassword = new JCheckBox("Show password");

        showPassword.setOpaque(false);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        char defaultEchoChar = passwordField.getEchoChar();

        showPassword.addActionListener(e ->
                passwordField.setEchoChar(
                        showPassword.isSelected()
                                ? (char) 0 : defaultEchoChar));

        form.add(showPassword);
        form.add(Box.createVerticalStrut(16));

        JButton loginButton = new JButton("Sign In");

        UITheme.stylePrimaryButton(loginButton);

        loginButton.setPreferredSize(new Dimension(340, 44));

        loginButton.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 44));

        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginButton.addActionListener(e -> handleLogin());

        form.add(loginButton);
        form.add(Box.createVerticalStrut(10));

        messageLabel.setForeground(UITheme.ERROR);
        form.add(messageLabel);

        form.add(Box.createVerticalStrut(12));

        JButton registerButton = new JButton(
                "Don't have an account? Create account");

        registerButton.setContentAreaFilled(false);
        registerButton.setBorder(new EmptyBorder(5, 0, 5, 0));
        registerButton.setForeground(UITheme.PRIMARY);
        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        registerButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        registerButton.addActionListener(e -> openRegisterScreen());

        form.add(registerButton);

        // Calculates form height according to its content
        Dimension preferredSize = form.getPreferredSize();

        form.setPreferredSize(
                new Dimension(340, preferredSize.height));

        getRootPane().setDefaultButton(loginButton);

        panel.add(form);

        return panel;
    }

    // Validates credentials and opens the dashboard
    private void handleLogin() {

        String email = emailField.getText();
        String password = new String(passwordField.getPassword());

        messageLabel.setText(" ");

        try {

            User user = authService.login(email, password);

            openDashboard(user);

        } catch (IllegalArgumentException e) {

            messageLabel.setForeground(UITheme.ERROR);
            messageLabel.setText(e.getMessage());

        } catch (SQLException e) {

            messageLabel.setForeground(UITheme.ERROR);
            messageLabel.setText("Unable to connect to the database.");
        }
    }

    // Opens the dashboard for the authenticated user
    private void openDashboard(User user) {

        DashboardFrame dashboardFrame = new DashboardFrame(user);

        dashboardFrame.setVisible(true);

        dispose();
    }

    // Opens the registration screen and closes login
    private void openRegisterScreen() {

        RegisterFrame registerFrame = new RegisterFrame();

        registerFrame.setVisible(true);

        dispose();
    }
}