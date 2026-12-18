package dashboard;

import components.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

// Provides navigation for the dashboard
public class SidebarPanel extends JPanel {

    private final Map<String, JButton> menuButtons =
            new LinkedHashMap<>();

    private final Consumer<String> navigationHandler;

    public SidebarPanel(Consumer<String> navigationHandler) {

        this.navigationHandler = navigationHandler;

        setLayout(new BorderLayout());
        setBackground(UITheme.SIDEBAR);
        setPreferredSize(new Dimension(230, 0));
        setBorder(new EmptyBorder(25, 15, 20, 15));

        add(createBrandPanel(), BorderLayout.NORTH);
        add(createMenuPanel(), BorderLayout.CENTER);
        add(createLogoutPanel(), BorderLayout.SOUTH);

        selectMenu("Dashboard");
    }

    // Creates the application branding section
    private JPanel createBrandPanel() {

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        JLabel logo = new JLabel("GPMS");

        logo.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 32));

        logo.setForeground(UITheme.WHITE);

        JLabel subtitle = new JLabel("Project Management");

        subtitle.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 13));

        subtitle.setForeground(new Color(148, 163, 184));

        panel.add(logo);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(35));

        return panel;
    }

    // Creates the dashboard navigation menu
    private JPanel createMenuPanel() {

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        String[] menuItems = {
                "Dashboard",
                "My Projects",
                "My Tasks",
                "Team Members",
                "Activity History"
        };

        for (String menuItem : menuItems) {

            JButton button = createMenuButton(menuItem);

            button.addActionListener(e -> {

                selectMenu(menuItem);
                navigationHandler.accept(menuItem);
            });

            menuButtons.put(menuItem, button);

            panel.add(button);
            panel.add(Box.createVerticalStrut(8));
        }

        return panel;
    }

    // Creates a reusable sidebar navigation button
    private JButton createMenuButton(String text) {

        JButton button = new JButton(text);

        button.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 15));

        button.setForeground(UITheme.WHITE);
        button.setBackground(UITheme.SIDEBAR);

        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        button.setPreferredSize(new Dimension(200, 45));
        button.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 45));

        button.setBorder(new EmptyBorder(10, 15, 10, 15));

        button.setFocusPainted(false);
        button.setContentAreaFilled(false);

        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.putClientProperty(
                "JButton.buttonType", "roundRect");

        return button;
    }

    // Highlights the currently selected menu
    public void selectMenu(String selectedMenu) {

        for (Map.Entry<String, JButton> entry
                : menuButtons.entrySet()) {

            JButton button = entry.getValue();

            boolean selected =
                    entry.getKey().equals(selectedMenu);

            button.setContentAreaFilled(selected);

            button.setBackground(
                    selected ? UITheme.PRIMARY : UITheme.SIDEBAR);

            button.setFont(new Font(
                    UITheme.FONT_FAMILY,
                    selected ? Font.BOLD : Font.PLAIN,
                    15));
        }
    }

    // Creates the logout section
    private JPanel createLogoutPanel() {

        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JButton logoutButton = createMenuButton("Logout");

        logoutButton.setForeground(new Color(252, 165, 165));

        logoutButton.addActionListener(e ->
                navigationHandler.accept("Logout"));

        panel.add(logoutButton, BorderLayout.CENTER);

        return panel;
    }
}