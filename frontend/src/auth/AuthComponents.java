package auth;

import components.UITheme;
import javax.swing.*;
import java.awt.*;

// Provides reusable components for authentication screens
public class AuthComponents {

    // Creates the common branding panel
    public static JPanel createBrandPanel() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.SIDEBAR);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel logo = new JLabel("GPMS");
        logo.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 48));
        logo.setForeground(UITheme.WHITE);

        JLabel title = new JLabel(
                "<html>Group Project<br>Management System</html>");

        title.setFont(new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));
        title.setForeground(UITheme.WHITE);

        JLabel description = new JLabel(
                "<html>Plan together. Work smarter.<br>"
                + "Achieve your goals as a team.</html>");

        description.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 16));

        description.setForeground(new Color(148, 163, 184));

        content.add(logo);
        content.add(Box.createVerticalStrut(24));
        content.add(title);
        content.add(Box.createVerticalStrut(16));
        content.add(description);

        panel.add(content);

        return panel;
    }

    // Adds a labelled input field to an authentication form
    public static void addFormField(JPanel form, String label,
                                    JTextField field) {

        JLabel fieldLabel = new JLabel(label);

        fieldLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        fieldLabel.setForeground(UITheme.TEXT);
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        field.setPreferredSize(new Dimension(340, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(fieldLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(field);
        form.add(Box.createVerticalStrut(18));
    }
}