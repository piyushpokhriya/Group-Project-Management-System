package dashboard;

import components.UITheme;
import components.RefreshUtil;
import model.User;
import service.DashboardService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// Displays dashboard statistics for the logged-in user
public class OverviewPanel extends JPanel {

    private final User user;

    private final Runnable createProjectAction;

    private final DashboardService dashboardService =
            new DashboardService();

    private final JLabel totalProjectsLabel =
            new JLabel("-");

    private final JLabel assignedTasksLabel =
            new JLabel("-");

    private final JLabel completedTasksLabel =
            new JLabel("-");

    private final JLabel overdueTasksLabel =
            new JLabel("-");

    private final JLabel messageLabel =
            new JLabel(" ");

    private Map<Integer, String> previousData =
            new HashMap<>();

    private boolean dataLoaded = false;

    public OverviewPanel(User user,
                         Runnable createProjectAction) {

        this.user = user;
        this.createProjectAction = createProjectAction;

        setLayout(new BorderLayout(0, 25));

        setBackground(UITheme.BACKGROUND);

        setBorder(new EmptyBorder(25, 25, 25, 25));

        add(createHeaderPanel(), BorderLayout.NORTH);

        add(createContentPanel(), BorderLayout.CENTER);

        add(messageLabel, BorderLayout.SOUTH);
    }

    // Creates the dashboard heading and refresh button
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(15, 0));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("Dashboard");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Welcome back, " + user.getFullName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);

        headingPanel.add(Box.createVerticalStrut(6));

        headingPanel.add(subtitle);

        JButton refreshButton = new JButton("Refresh");

        UITheme.styleSecondaryButton(refreshButton);

        refreshButton.addActionListener(
                e -> loadStatistics(true));

        panel.add(headingPanel, BorderLayout.CENTER);

        panel.add(
                UITheme.createButtonPanel(refreshButton),
                BorderLayout.EAST);

        return panel;
    }

    // Creates statistics and quick action sections
    private JPanel createContentPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JPanel statisticsPanel = createStatisticsPanel();

        JPanel quickActionsPanel = createQuickActionsPanel();

        statisticsPanel.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        quickActionsPanel.setAlignmentX(
                Component.LEFT_ALIGNMENT);

        panel.add(statisticsPanel);

        panel.add(Box.createVerticalStrut(25));

        panel.add(quickActionsPanel);

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    // Creates the dashboard statistics grid
    private JPanel createStatisticsPanel() {

        JPanel panel = new JPanel(
                new GridLayout(2, 2, 18, 18));

        panel.setOpaque(false);

        panel.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 280));

        panel.add(createStatCard(
                "Total Projects",
                totalProjectsLabel,
                UITheme.PRIMARY,
                "Your non-archived projects"));

        panel.add(createStatCard(
                "Assigned Tasks",
                assignedTasksLabel,
                new Color(37, 99, 235),
                "Tasks assigned to you"));

        panel.add(createStatCard(
                "Completed Tasks",
                completedTasksLabel,
                UITheme.SUCCESS,
                "Tasks you have completed"));

        panel.add(createStatCard(
                "Overdue Tasks",
                overdueTasksLabel,
                UITheme.ERROR,
                "Your tasks past their deadline"));

        return panel;
    }

    // Creates a reusable statistics card
    private JPanel createStatCard(
            String title,
            JLabel valueLabel,
            Color valueColor,
            String description) {

        JPanel card = new JPanel();

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS));

        card.setBackground(UITheme.WHITE);

        card.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                UITheme.BORDER),
                        new EmptyBorder(16, 20, 16, 20)));

        JLabel titleLabel = new JLabel(title);

        titleLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        titleLabel.setForeground(UITheme.SECONDARY_TEXT);

        valueLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 32));

        valueLabel.setForeground(valueColor);

        JLabel descriptionLabel =
                new JLabel(description);

        descriptionLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        descriptionLabel.setForeground(
                UITheme.SECONDARY_TEXT);

        card.add(titleLabel);

        card.add(Box.createVerticalStrut(8));

        card.add(valueLabel);

        card.add(Box.createVerticalStrut(6));

        card.add(descriptionLabel);

        return card;
    }

    // Creates quick project navigation controls
    private JPanel createQuickActionsPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 15));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                UITheme.BORDER),
                        new EmptyBorder(20, 20, 20, 20)));

        panel.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 160));

        JLabel heading = new JLabel("Quick Actions");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 18));

        heading.setForeground(UITheme.TEXT);

        JLabel description = new JLabel(
                "Create and manage your group projects.");

        description.setForeground(UITheme.SECONDARY_TEXT);

        JButton createProjectButton =
                new JButton("Create New Project");

        UITheme.stylePrimaryButton(createProjectButton);

        createProjectButton.addActionListener(
                e -> createProjectAction.run());

        panel.add(heading, BorderLayout.NORTH);

        panel.add(description, BorderLayout.CENTER);

        panel.add(
                UITheme.createButtonPanel(createProjectButton),
                BorderLayout.SOUTH);

        return panel;
    }

    // Refreshes statistics when the dashboard is opened
    public void refreshStatistics() {

        loadStatistics(false);
    }

    // Loads actual statistics and displays refresh feedback
    private void loadStatistics(boolean manualRefresh) {

        try {

            int[] statistics =
                    dashboardService.getDashboardStatistics(
                            user.getUserId());

            Map<Integer, String> newData =
                    createSnapshot(statistics);

            updateStatistics(
                    statistics[0],
                    statistics[1],
                    statistics[2],
                    statistics[3]);

            if (manualRefresh && dataLoaded) {

                showMessage(
                        RefreshUtil.getRefreshMessage(
                                previousData, newData),
                        false);

            } else {

                showMessage(
                        "Dashboard updated successfully. | "
                        + RefreshUtil.getRefreshTime(),
                        false);
            }

            previousData = newData;

            dataLoaded = true;

        } catch (SQLException | IllegalArgumentException e) {

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }
    }

    // Creates a snapshot of dashboard statistics
    private Map<Integer, String> createSnapshot(
            int[] statistics) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (int i = 0; i < statistics.length; i++) {

            snapshot.put(
                    i, String.valueOf(statistics[i]));
        }

        return snapshot;
    }

    // Updates the values displayed on statistics cards
    public void updateStatistics(
            int totalProjects,
            int assignedTasks,
            int completedTasks,
            int overdueTasks) {

        totalProjectsLabel.setText(
                String.valueOf(totalProjects));

        assignedTasksLabel.setText(
                String.valueOf(assignedTasks));

        completedTasksLabel.setText(
                String.valueOf(completedTasks));

        overdueTasksLabel.setText(
                String.valueOf(overdueTasks));
    }

    // Displays refresh success and failure messages
    private void showMessage(
            String message, boolean error) {

        messageLabel.setText(message);

        messageLabel.setForeground(
                error
                        ? UITheme.ERROR
                        : UITheme.SUCCESS);
    }
}