package auth;

import components.UITheme;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

// Displays live password strength based on password requirements
public class PasswordStrength extends JPanel {

    private final JProgressBar strengthBar = new JProgressBar(0, 5);

    private final JLabel strengthLabel =
            new JLabel("Password strength");

    public PasswordStrength(JPasswordField passwordField) {

        setLayout(new BorderLayout(0, 6));
        setOpaque(false);

        setAlignmentX(Component.LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));

        strengthLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        strengthLabel.setForeground(UITheme.SECONDARY_TEXT);

        strengthBar.setPreferredSize(new Dimension(340, 6));
        strengthBar.setBackground(UITheme.BORDER);

        add(strengthLabel, BorderLayout.NORTH);
        add(strengthBar, BorderLayout.CENTER);

        // Updates strength whenever the password changes
        passwordField.getDocument().addDocumentListener(
                new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                updateStrength(passwordField);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateStrength(passwordField);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateStrength(passwordField);
            }
        });
    }

    // Calculates the password score using five requirements
    private int calculateStrength(String password) {

        int score = 0;

        if (password.length() >= 8) {
            score++;
        }

        if (password.matches("(?s).*[A-Z].*")) {
            score++;
        }

        if (password.matches("(?s).*[a-z].*")) {
            score++;
        }

        if (password.matches("(?s).*[0-9].*")) {
            score++;
        }

        if (password.matches("(?s).*\\p{Punct}.*")) {
            score++;
        }

        return score;
    }

    // Updates the progress bar, label and color
    private void updateStrength(JPasswordField passwordField) {

        String password = new String(passwordField.getPassword());

        int score = calculateStrength(password);

        strengthBar.setValue(score);

        if (password.isEmpty()) {

            strengthLabel.setText("Password strength");
            strengthLabel.setForeground(UITheme.SECONDARY_TEXT);

        } else if (score < 3) {

            setStrength("Weak", UITheme.ERROR);

        } else if (score < 5) {

            setStrength("Medium", UITheme.WARNING);

        } else {

            setStrength("Strong", UITheme.SUCCESS);
        }
    }

    // Applies the corresponding strength color
    private void setStrength(String strength, Color color) {

        strengthLabel.setText("Password strength: " + strength);
        strengthLabel.setForeground(color);
        strengthBar.setForeground(color);
    }
}