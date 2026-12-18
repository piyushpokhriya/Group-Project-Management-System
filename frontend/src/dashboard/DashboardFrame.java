package dashboard;

import auth.LoginFrame;
import components.UITheme;
import model.User;
import projects.ProjectsPanel;
import members.TeamMembersPanel;
import tasks.TasksPanel;
import history.ActivityHistoryPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// Manages the main application window and module navigation
public class DashboardFrame extends JFrame {

    private final User user;

    private final SidebarPanel sidebarPanel;

    private final OverviewPanel overviewPanel;

    private final ProjectsPanel projectsPanel;

    private final TeamMembersPanel teamMembersPanel;

    private final TasksPanel tasksPanel;

    private final ActivityHistoryPanel activityHistoryPanel;

    private final CardLayout cardLayout =
            new CardLayout();

    private final JPanel contentPanel =
            new JPanel(cardLayout);

    public DashboardFrame(User user) {

        this.user = user;

        setTitle("GPMS - Dashboard");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setSize(1280, 800);

        setMinimumSize(new Dimension(1000, 650));

        setLocationRelativeTo(null);

        setExtendedState(JFrame.MAXIMIZED_BOTH);

        sidebarPanel = new SidebarPanel(this::navigate);

        overviewPanel = new OverviewPanel(
                user,
                () -> navigate("My Projects"));

        projectsPanel = new ProjectsPanel(user);

        teamMembersPanel = new TeamMembersPanel(user);

        tasksPanel = new TasksPanel(user);

        activityHistoryPanel =
                new ActivityHistoryPanel(user);

        initializeModulePanels();

        setContentPane(createMainPanel());

        navigate("Dashboard");
    }

    // Registers application modules with the card layout
    private void initializeModulePanels() {

        contentPanel.setBackground(UITheme.BACKGROUND);

        contentPanel.add(
                overviewPanel, "Dashboard");

        contentPanel.add(
                projectsPanel, "My Projects");

        contentPanel.add(
                tasksPanel, "My Tasks");

        contentPanel.add(
                teamMembersPanel, "Team Members");

        contentPanel.add(
                activityHistoryPanel, "Activity History");
    }

    // Creates the main dashboard layout
    private JPanel createMainPanel() {

        JPanel mainPanel = new JPanel(
                new BorderLayout());

        mainPanel.setBackground(UITheme.BACKGROUND);

        JPanel workspacePanel = new JPanel(
                new BorderLayout());

        workspacePanel.setBackground(UITheme.BACKGROUND);

        workspacePanel.add(
                createTopBar(), BorderLayout.NORTH);

        workspacePanel.add(
                contentPanel, BorderLayout.CENTER);

        mainPanel.add(
                sidebarPanel, BorderLayout.WEST);

        mainPanel.add(
                workspacePanel, BorderLayout.CENTER);

        return mainPanel;
    }

    // Displays workspace and logged-in user information
    private JPanel createTopBar() {

        JPanel panel = new JPanel(
                new BorderLayout(15, 0));

        panel.setBackground(UITheme.WHITE);

        panel.setPreferredSize(
                new Dimension(0, 75));

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(
                                0, 0, 1, 0,
                                UITheme.BORDER),
                        new EmptyBorder(12, 25, 12, 25)));

        JLabel workspaceLabel =
                new JLabel("Workspace");

        workspaceLabel.setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.BOLD, 20));

        workspaceLabel.setForeground(UITheme.TEXT);

        JPanel userPanel = new JPanel();

        userPanel.setLayout(
                new BoxLayout(
                        userPanel, BoxLayout.Y_AXIS));

        userPanel.setOpaque(false);

        JLabel nameLabel =
                new JLabel(user.getFullName());

        nameLabel.setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.BOLD, 14));

        nameLabel.setForeground(UITheme.TEXT);

        JLabel emailLabel =
                new JLabel(user.getEmail());

        emailLabel.setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.PLAIN, 12));

        emailLabel.setForeground(
                UITheme.SECONDARY_TEXT);

        nameLabel.setAlignmentX(
                Component.RIGHT_ALIGNMENT);

        emailLabel.setAlignmentX(
                Component.RIGHT_ALIGNMENT);

        userPanel.add(nameLabel);

        userPanel.add(Box.createVerticalStrut(4));

        userPanel.add(emailLabel);

        panel.add(
                workspaceLabel, BorderLayout.WEST);

        panel.add(
                userPanel, BorderLayout.EAST);

        return panel;
    }

    // Navigates between modules and refreshes their data
    private void navigate(String moduleName) {

        if ("Logout".equals(moduleName)) {

            logout();

            return;
        }

        switch (moduleName) {

            case "Dashboard":

                overviewPanel.refreshStatistics();

                break;

            case "My Projects":

                projectsPanel.refreshProjects();

                break;

            case "My Tasks":

                tasksPanel.refreshProjects();

                break;

            case "Team Members":

                teamMembersPanel.refreshProjects();

                break;

            case "Activity History":

                activityHistoryPanel.refreshProjects();

                break;

            default:

                return;
        }

        cardLayout.show(
                contentPanel, moduleName);

        sidebarPanel.selectMenu(moduleName);
    }

    // Ends the current user session
    private void logout() {

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {

            new LoginFrame().setVisible(true);

            dispose();
        }
    }
}