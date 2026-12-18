package members;

import components.UITheme;
import components.RefreshUtil;

import model.User;
import model.Project;
import model.ProjectMember;

import service.ProjectProgressService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.sql.SQLException;

// Displays individual member workload and weighted progress
public class MemberWorkloadDialog extends JDialog {

    private final User user;
    private final Project project;
    private final ProjectMember member;

    private final ProjectProgressService progressService =
            new ProjectProgressService();

    private final String[] statisticNames = {
            "Total Assigned Tasks",
            "Pending Tasks",
            "In Progress Tasks",
            "Completed Tasks",
            "Overdue Tasks",
            "Blocked Tasks"
    };

    private final Color[] statisticColors = {
            UITheme.PRIMARY,
            UITheme.SECONDARY_TEXT,
            UITheme.PRIMARY,
            UITheme.SUCCESS,
            UITheme.ERROR,
            UITheme.WARNING
    };

    private final JLabel[] statisticLabels =
            new JLabel[statisticNames.length];

    private final JProgressBar progressBar =
            new JProgressBar(0, 100);

    private final JLabel messageLabel =
            new JLabel(" ");

    public MemberWorkloadDialog(
            Window owner,
            User user,
            Project project,
            ProjectMember member) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.project = project;
        this.member = member;

        setTitle("Member Workload");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        configureDialogSize();

        setLocationRelativeTo(owner);

        refreshWorkload();
    }

    // Adjusts dialog size according to available screen space
    private void configureDialogSize() {

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(720, screen.width - 40),
                Math.min(590, screen.height - 40));
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 18));

        panel.setBackground(UITheme.BACKGROUND);

        panel.setBorder(
                new EmptyBorder(20, 25, 20, 25));

        panel.add(
                createHeaderPanel(),
                BorderLayout.NORTH);

        JPanel content = new JPanel(
                new BorderLayout(0, 15));

        content.setOpaque(false);

        content.add(
                createStatisticsPanel(),
                BorderLayout.CENTER);

        content.add(
                createProgressPanel(),
                BorderLayout.SOUTH);

        JScrollPane scrollPane =
                new JScrollPane(content);

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar()
                .setUnitIncrement(16);

        scrollPane.getViewport()
                .setBackground(UITheme.BACKGROUND);

        panel.add(scrollPane, BorderLayout.CENTER);

        panel.add(
                createActionPanel(),
                BorderLayout.SOUTH);

        return panel;
    }

    // Displays member and project information
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading =
                new JLabel("Member Workload");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel memberLabel = new JLabel(
                "Member #" + member.getMemberNumber()
                + " - " + member.getFullName()
                + " (" + member.getRole() + ")");

        memberLabel.setForeground(UITheme.SECONDARY_TEXT);

        JLabel projectLabel = new JLabel(
                "Project: " + project.getProjectName());

        projectLabel.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading);

        panel.add(Box.createVerticalStrut(6));

        panel.add(memberLabel);

        panel.add(Box.createVerticalStrut(4));

        panel.add(projectLabel);

        return panel;
    }

    // Creates workload statistic cards
    private JPanel createStatisticsPanel() {

        JPanel panel = new JPanel(
                new GridLayout(3, 2, 12, 12));

        panel.setOpaque(false);

        for (int i = 0; i < statisticNames.length; i++) {

            statisticLabels[i] = new JLabel("-");

            panel.add(createStatisticCard(
                    statisticNames[i],
                    statisticLabels[i],
                    statisticColors[i]));
        }

        return panel;
    }

    // Creates a reusable statistic card
    private JPanel createStatisticCard(
            String title,
            JLabel valueLabel,
            Color valueColor) {

        JPanel card = new JPanel();

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS));

        card.setBackground(UITheme.WHITE);

        card.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                UITheme.BORDER),
                        new EmptyBorder(12, 16, 12, 16)));

        JLabel titleLabel = new JLabel(title);

        titleLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 13));

        titleLabel.setForeground(UITheme.SECONDARY_TEXT);

        valueLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 26));

        valueLabel.setForeground(valueColor);

        card.add(titleLabel);

        card.add(Box.createVerticalStrut(6));

        card.add(valueLabel);

        return card;
    }

    // Displays weighted progress of assigned tasks
    private JPanel createProgressPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                UITheme.BORDER),
                        new EmptyBorder(15, 16, 15, 16)));

        JLabel heading =
                new JLabel("Weighted Task Progress");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 15));

        heading.setForeground(UITheme.TEXT);

        progressBar.setStringPainted(true);

        progressBar.setString("-");

        progressBar.setForeground(UITheme.SUCCESS);

        progressBar.setPreferredSize(
                new Dimension(300, 24));

        JLabel hint = new JLabel(
                "<html>Progress is calculated using task weights."
                + "<br>Overdue and blocked tasks may overlap.</html>");

        hint.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 12));

        hint.setForeground(UITheme.SECONDARY_TEXT);

        panel.add(heading, BorderLayout.NORTH);

        panel.add(progressBar, BorderLayout.CENTER);

        panel.add(hint, BorderLayout.SOUTH);

        return panel;
    }

    // Creates refresh and close buttons
    private JPanel createActionPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 8));

        panel.setOpaque(false);

        JButton refreshButton =
                new JButton("Refresh");

        JButton closeButton =
                new JButton("Close");

        UITheme.styleSecondaryButton(refreshButton);

        UITheme.styleSecondaryButton(closeButton);

        refreshButton.addActionListener(
                e -> refreshWorkload());

        closeButton.addActionListener(
                e -> dispose());

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(
                UITheme.createButtonPanel(
                        refreshButton, closeButton),
                BorderLayout.SOUTH);

        return panel;
    }

    // Loads workload statistics and weighted progress
    private void refreshWorkload() {

        try {

            int projectId = project.getProjectId();

            int memberUserId = member.getUserId();

            int userId = user.getUserId();

            int[] statistics =
                    progressService.getMemberWorkload(
                            projectId,
                            memberUserId,
                            userId);

            double progress =
                    progressService.getMemberProgress(
                            projectId,
                            memberUserId,
                            userId);

            for (int i = 0; i < statisticLabels.length; i++) {

                statisticLabels[i].setText(
                        String.valueOf(statistics[i]));
            }

            progressBar.setValue(
                    (int) Math.round(progress));

            progressBar.setString(
                    String.format("%.1f%%", progress));

            messageLabel.setText(
                    "Workload updated successfully. | "
                    + RefreshUtil.getRefreshTime());

            messageLabel.setForeground(UITheme.SUCCESS);

        } catch (IllegalArgumentException e) {

            clearStatistics();

            messageLabel.setText(e.getMessage());

            messageLabel.setForeground(UITheme.ERROR);

        } catch (SQLException e) {

            clearStatistics();

            messageLabel.setText(
                    RefreshUtil.getErrorMessage());

            messageLabel.setForeground(UITheme.ERROR);
        }
    }

    // Clears unavailable workload statistics
    private void clearStatistics() {

        for (JLabel label : statisticLabels) {

            label.setText("-");
        }

        progressBar.setValue(0);

        progressBar.setString("-");
    }
}