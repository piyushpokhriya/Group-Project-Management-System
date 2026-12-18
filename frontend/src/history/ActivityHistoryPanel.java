package history;

import components.UITheme;
import components.RefreshUtil;

import model.ActivityLog;
import model.Project;
import model.User;

import service.ActivityLogService;
import service.ProjectService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Displays authorized project activity history
public class ActivityHistoryPanel extends JPanel {

    private final User user;

    private final ProjectService projectService =
            new ProjectService();

    private final ActivityLogService activityService =
            new ActivityLogService();

    private List<ActivityLog> activities =
            new ArrayList<>();

    private List<ActivityLog> visibleActivities =
            new ArrayList<>();

    private boolean loading = false;

    private boolean loadSuccessful = false;

    private final JComboBox<Project> projectComboBox =
            new JComboBox<>();

    private final JComboBox<String> filterBox =
            new JComboBox<>(new String[]{"All Activities"});

    private final JButton viewButton =
            new JButton("View Details");

    private final JLabel messageLabel =
            new JLabel(" ");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, hh:mm a");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Date & Time",
                            "Activity",
                            "Performed By",
                            "Description"
                    }, 0) {

                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }
            };

    private final JTable activityTable =
            new JTable(tableModel);

    public ActivityHistoryPanel(User user) {

        this.user = user;

        setLayout(new BorderLayout(0, 20));

        setBackground(UITheme.BACKGROUND);

        setBorder(
                new EmptyBorder(25, 25, 25, 25));

        add(createHeaderPanel(), BorderLayout.NORTH);

        add(createTablePanel(), BorderLayout.CENTER);

        add(createBottomPanel(), BorderLayout.SOUTH);

        updateActionButtons();
    }

    // Creates the heading and activity filters
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 18));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(
                        headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading =
                new JLabel("Activity History");

        heading.setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.BOLD, 28));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Track project changes and recorded activities.");

        subtitle.setForeground(
                UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);

        headingPanel.add(Box.createVerticalStrut(6));

        headingPanel.add(subtitle);

        JPanel controls = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT, 10, 5));

        controls.setOpaque(false);

        configureProjectComboBox();

        projectComboBox.setPreferredSize(
                new Dimension(250, 40));

        filterBox.setPreferredSize(
                new Dimension(190, 40));

        projectComboBox.addActionListener(e -> {

            if (!loading) {

                loadActivities(false);
            }
        });

        filterBox.addActionListener(e -> {

            if (!loading && loadSuccessful) {

                applyFilter();

                showActivityCount();
            }
        });

        controls.add(new JLabel("Project:"));

        controls.add(projectComboBox);

        controls.add(new JLabel("Activity:"));

        controls.add(filterBox);

        panel.add(
                headingPanel, BorderLayout.NORTH);

        panel.add(
                controls, BorderLayout.SOUTH);

        return panel;
    }

    // Displays project names in the selection box
    private void configureProjectComboBox() {

        projectComboBox.setRenderer(
                new DefaultListCellRenderer() {

                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean isSelected,
                            boolean cellHasFocus) {

                        super.getListCellRendererComponent(
                                list,
                                value,
                                index,
                                isSelected,
                                cellHasFocus);

                        if (value instanceof Project project) {

                            setText(
                                    project.getProjectName()
                                    + " ("
                                    + project.getStatus()
                                    + ")");

                        } else {

                            setText("No projects available");
                        }

                        return this;
                    }
                });
    }

    // Creates the read-only activity history table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(
                new BorderLayout());

        panel.setBackground(UITheme.WHITE);

        activityTable.setRowHeight(42);

        activityTable.setBackground(UITheme.WHITE);

        activityTable.setForeground(UITheme.TEXT);

        activityTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        activityTable.setFillsViewportHeight(true);

        activityTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        activityTable.setShowVerticalLines(false);

        activityTable.setShowHorizontalLines(true);

        activityTable.setGridColor(UITheme.BORDER);

        activityTable.getTableHeader()
                .setReorderingAllowed(false);

        activityTable.getTableHeader()
                .setPreferredSize(
                        new Dimension(0, 40));

        activityTable.getTableHeader().setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.BOLD, 13));

        int[] columnWidths = {
                200, 190, 180, 450
        };

        for (int i = 0; i < columnWidths.length; i++) {

            activityTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        activityTable.getSelectionModel()
                .addListSelectionListener(
                        e -> updateActionButtons());

        JScrollPane scrollPane =
                new JScrollPane(activityTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(
                        UITheme.BORDER));

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Creates activity history action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton refreshButton =
                new JButton("Refresh");

        UITheme.styleSecondaryButton(viewButton);

        UITheme.styleSecondaryButton(refreshButton);

        viewButton.addActionListener(
                e -> viewActivityDetails());

        refreshButton.addActionListener(
                e -> loadProjects(true));

        panel.add(
                messageLabel, BorderLayout.NORTH);

        panel.add(
                UITheme.createButtonPanel(
                        viewButton, refreshButton),
                BorderLayout.SOUTH);

        return panel;
    }

    // Refreshes projects when the module is opened
    public void refreshProjects() {

        loadProjects(false);
    }

    // Loads accessible projects and preserves selection
    private void loadProjects(boolean manualRefresh) {

        Project selectedProject =
                (Project) projectComboBox.getSelectedItem();

        int selectedProjectId =
                selectedProject == null
                        ? -1
                        : selectedProject.getProjectId();

        loading = true;

        try {

            List<Project> projects =
                    projectService.getUserProjects(
                            user.getUserId());

            projectComboBox.removeAllItems();

            for (Project project : projects) {

                projectComboBox.addItem(project);

                if (project.getProjectId()
                        == selectedProjectId) {

                    projectComboBox.setSelectedItem(
                            project);
                }
            }

        } catch (SQLException | IllegalArgumentException e) {

            projectComboBox.removeAllItems();

            clearActivities();

            showMessage(
                    RefreshUtil.getErrorMessage(), true);

            return;

        } finally {

            loading = false;
        }

        loadActivities(manualRefresh);
    }

    // Loads permitted activities for the selected project
    private void loadActivities(boolean manualRefresh) {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        loadSuccessful = false;

        updateActionButtons();

        if (project == null) {

            clearActivities();

            showMessage(
                    "No project selected.", false);

            return;
        }

        try {

            activities =
                    activityService.getProjectActivities(
                            project.getProjectId(),
                            user.getUserId());

            loadSuccessful = true;

            loadActivityFilters();

            applyFilter();

            if (manualRefresh) {

                showMessage(
                        "Refreshed successfully. "
                        + visibleActivities.size()
                        + " activity record(s) found. | "
                        + RefreshUtil.getRefreshTime(),
                        false);

                messageLabel.setForeground(
                        UITheme.SUCCESS);

            } else {

                showActivityCount();
            }

        } catch (IllegalArgumentException e) {

            clearActivities();

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            clearActivities();

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }

        updateActionButtons();
    }

    // Creates activity filters from available history
    private void loadActivityFilters() {

        String selectedFilter =
                (String) filterBox.getSelectedItem();

        List<String> actionTypes = activities.stream()
                .map(ActivityLog::getAction)
                .distinct()
                .sorted()
                .toList();

        loading = true;

        try {

            filterBox.removeAllItems();

            filterBox.addItem("All Activities");

            for (String action : actionTypes) {

                filterBox.addItem(action);
            }

            if (actionTypes.contains(selectedFilter)) {

                filterBox.setSelectedItem(
                        selectedFilter);
            }

        } finally {

            loading = false;
        }
    }

    // Filters and displays the loaded activity records
    private void applyFilter() {

        String filter =
                (String) filterBox.getSelectedItem();

        visibleActivities = activities.stream()
                .filter(activity ->
                        filter == null
                        || "All Activities".equals(filter)
                        || filter.equals(activity.getAction()))
                .toList();

        tableModel.setRowCount(0);

        for (ActivityLog activity : visibleActivities) {

            tableModel.addRow(new Object[]{
                    activity.getCreatedAt()
                            .format(DATE_FORMAT),
                    activity.getAction(),
                    activity.getPerformedBy(),
                    activity.getDescription()
            });
        }

        updateActionButtons();
    }

    // Clears activity data when it is unavailable
    private void clearActivities() {

        loadSuccessful = false;

        activities = new ArrayList<>();

        visibleActivities = new ArrayList<>();

        tableModel.setRowCount(0);

        loading = true;

        try {

            filterBox.removeAllItems();

            filterBox.addItem("All Activities");

        } finally {

            loading = false;
        }

        updateActionButtons();
    }

    // Retrieves the selected activity record
    private ActivityLog getSelectedActivity() {

        int selectedRow =
                activityTable.getSelectedRow();

        if (selectedRow == -1) {

            return null;
        }

        int modelRow =
                activityTable.convertRowIndexToModel(
                        selectedRow);

        if (modelRow < 0
                || modelRow >= visibleActivities.size()) {

            return null;
        }

        return visibleActivities.get(modelRow);
    }

    // Enables actions when valid activity data is available
    private void updateActionButtons() {

        viewButton.setEnabled(
                loadSuccessful
                && getSelectedActivity() != null);

        filterBox.setEnabled(loadSuccessful);
    }

    // Displays the complete selected activity details
    private void viewActivityDetails() {

        ActivityLog activity =
                getSelectedActivity();

        if (activity == null || !loadSuccessful) {

            return;
        }

        Project project =
                (Project) projectComboBox.getSelectedItem();

        if (project == null) {

            return;
        }

        String details =
                "Project: " + project.getProjectName()
                + "\n\nActivity: " + activity.getAction()
                + "\nPerformed By: "
                + activity.getPerformedBy()
                + "\nDate & Time: "
                + activity.getCreatedAt().format(DATE_FORMAT)
                + "\n\nDescription:\n"
                + activity.getDescription();

        JTextArea detailsArea =
                new JTextArea(details, 14, 45);

        detailsArea.setEditable(false);

        detailsArea.setLineWrap(true);

        detailsArea.setWrapStyleWord(true);

        detailsArea.setFont(
                new Font(
                        UITheme.FONT_FAMILY,
                        Font.PLAIN, 14));

        detailsArea.setBackground(UITheme.WHITE);

        detailsArea.setCaretPosition(0);

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(detailsArea),
                "Activity Details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // Displays the number of visible activity records
    private void showActivityCount() {

        showMessage(
                visibleActivities.size()
                + " activity record(s) found.",
                false);
    }

    // Displays operation messages
    private void showMessage(
            String message, boolean error) {

        messageLabel.setText(message);

        messageLabel.setForeground(
                error
                        ? UITheme.ERROR
                        : UITheme.SECONDARY_TEXT);
    }
}