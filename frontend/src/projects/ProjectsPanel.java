package projects;

import components.UITheme;
import components.RefreshUtil;
import model.Project;
import model.User;
import service.ProjectService;
import service.ProjectProgressService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

 // Displays and manages projects accessible to the user
public class ProjectsPanel extends JPanel {

    private final User user;

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectProgressService progressService =
            new ProjectProgressService();

    private List<Project> projects = new ArrayList<>();

    private Map<Integer, String> projectRoles =
            new HashMap<>();

    private Map<Integer, String> projectProgress =
            new HashMap<>();

    private Map<Integer, String> previousData =
            new HashMap<>();

    private boolean dataLoaded = false;

    private boolean loadSuccessful = false;

    private String loadedFilter = "";

    private final JComboBox<String> filterBox =
            new JComboBox<>(new String[]{
                    "All Projects",
                    "Active",
                    "Completed",
                    "Archived"
            });

    private final JButton createButton =
            new JButton("New Project");

    private final JButton viewButton =
            new JButton("View Project");

    private final JButton editButton =
            new JButton("Edit Project");

    private final JButton archiveButton =
            new JButton("Archive Project");

    private final JLabel messageLabel =
            new JLabel(" ");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Project ID",
                            "Project Name",
                            "Start Date",
                            "Deadline",
                            "Status",
                            "Your Role",
                            "Progress (%)"
                    }, 0) {

                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }
            };

    private final JTable projectTable =
            new JTable(tableModel);

    public ProjectsPanel(User user) {

        this.user = user;

        setLayout(new BorderLayout(0, 20));

        setBackground(UITheme.BACKGROUND);

        setBorder(new EmptyBorder(25, 25, 25, 25));

        add(createHeaderPanel(), BorderLayout.NORTH);

        add(createTablePanel(), BorderLayout.CENTER);

        add(createBottomPanel(), BorderLayout.SOUTH);

        updateActionButtons();
    }

    // Creates the heading and project filter
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 18));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("My Projects");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Create, manage and track your projects.");

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);

        headingPanel.add(Box.createVerticalStrut(6));

        headingPanel.add(subtitle);

        panel.add(headingPanel, BorderLayout.NORTH);

        JPanel controls = new JPanel(
                new BorderLayout(10, 0));

        controls.setOpaque(false);

        JPanel filterPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));

        filterPanel.setOpaque(false);

        JLabel filterLabel = new JLabel("Filter:");

        filterLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        filterBox.setPreferredSize(
                new Dimension(180, 40));

        filterBox.addActionListener(
                e -> loadProjects(false));

        filterPanel.add(filterLabel);

        filterPanel.add(filterBox);

        UITheme.stylePrimaryButton(createButton);

        createButton.addActionListener(
                e -> openProjectForm(null));

        controls.add(filterPanel, BorderLayout.CENTER);

        controls.add(createButton, BorderLayout.EAST);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    // Creates the read-only project table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBackground(UITheme.WHITE);

        projectTable.setRowHeight(42);

        projectTable.setBackground(UITheme.WHITE);

        projectTable.setForeground(UITheme.TEXT);

        projectTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        projectTable.setFillsViewportHeight(true);

        projectTable.setAutoCreateRowSorter(true);

        projectTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        projectTable.setShowVerticalLines(false);

        projectTable.setShowHorizontalLines(true);

        projectTable.setGridColor(UITheme.BORDER);

        projectTable.getTableHeader()
                .setReorderingAllowed(false);

        projectTable.getTableHeader().setPreferredSize(
                new Dimension(0, 40));

        projectTable.getTableHeader().setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        int[] columnWidths = {
                90, 220, 120, 120, 110, 110, 130
        };

        for (int i = 0; i < columnWidths.length; i++) {

            projectTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        projectTable.getSelectionModel()
                .addListSelectionListener(
                        e -> updateActionButtons());

        JScrollPane scrollPane =
                new JScrollPane(projectTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Creates reusable project action button panels
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton refreshButton = new JButton("Refresh");

        UITheme.styleSecondaryButton(viewButton);

        UITheme.styleSecondaryButton(editButton);

        UITheme.styleDangerButton(archiveButton);

        UITheme.styleSecondaryButton(refreshButton);

        viewButton.addActionListener(e -> viewProject());

        editButton.addActionListener(e -> editProject());

        archiveButton.addActionListener(
                e -> changeProjectStatus());

        refreshButton.addActionListener(
                e -> loadProjects(true));

        JPanel firstRow = UITheme.createButtonPanel(
                viewButton,
                editButton,
                archiveButton
        );

        JPanel secondRow = UITheme.createButtonPanel(
                refreshButton
        );

        JPanel buttons = new JPanel();

        buttons.setLayout(
                new BoxLayout(buttons, BoxLayout.Y_AXIS));

        buttons.setOpaque(false);

        firstRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        secondRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        buttons.add(firstRow);

        buttons.add(Box.createVerticalStrut(8));

        buttons.add(secondRow);

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    // Refreshes projects when the module is opened
    public void refreshProjects() {

        loadProjects(false);
    }

    // Retrieves formatted project progress for the Team Lead
    private String getProgressText(
            int projectId,
            String role) throws SQLException {

        if (!"Lead".equals(role)) {

            return "-";
        }

        double progress =
                progressService.getProjectProgress(
                        projectId,
                        user.getUserId());

        return String.format("%.1f%%", progress);
    }

    // Creates a snapshot for detecting project changes
    private Map<Integer, String> createSnapshot(
            List<Project> projectList,
            Map<Integer, String> roles,
            Map<Integer, String> progressValues) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (Project project : projectList) {

            String details =
                    project.getProjectName().length()
                    + ":" + project.getProjectName()
                    + "|" + project.getStartDate()
                    + "|" + project.getDueDate()
                    + "|" + project.getStatus()
                    + "|" + roles.get(project.getProjectId())
                    + "|" + project.getDescription()
                    + "|" + progressValues.getOrDefault(
                            project.getProjectId(), "-");

            snapshot.put(
                    project.getProjectId(), details);
        }

        return snapshot;
    }

    // Loads projects and compares successfully refreshed data
    private void loadProjects(boolean manualRefresh) {

        String filter =
                (String) filterBox.getSelectedItem();

        boolean sameFilter =
                loadedFilter.equals(filter);

        loadSuccessful = false;

        updateActionButtons();

        try {

            List<Project> newProjects =
                    projectService.getFilteredProjects(
                            user.getUserId(), filter);

            Map<Integer, String> newRoles =
                    new HashMap<>();

            Map<Integer, String> newProgress =
                    new HashMap<>();

            for (Project project : newProjects) {

                int projectId = project.getProjectId();

                String role = projectService.getUserRole(
                        projectId,
                        user.getUserId());

                newRoles.put(projectId, role);

                newProgress.put(
                        projectId,
                        getProgressText(projectId, role));
            }

            Map<Integer, String> newData =
                    createSnapshot(
                            newProjects,
                            newRoles,
                            newProgress);

            boolean compareChanges =
                    manualRefresh
                    && dataLoaded
                    && sameFilter;

            projects = newProjects;

            projectRoles = newRoles;

            projectProgress = newProgress;

            populateProjectTable();

            if (compareChanges) {

                showMessage(
                        RefreshUtil.getRefreshMessage(
                                previousData, newData),
                        false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else if (manualRefresh) {

                showMessage(
                        "Refreshed successfully. "
                        + projects.size()
                        + " project(s) found. | "
                        + RefreshUtil.getRefreshTime(),
                        false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else {

                showMessage(
                        projects.size()
                        + " project(s) found.", false);
            }

            previousData = newData;

            loadedFilter = filter;

            dataLoaded = true;

            loadSuccessful = true;

        } catch (SQLException | IllegalArgumentException e) {

            // Preserves old data only for the same filter
            if (!sameFilter
                    || e instanceof IllegalArgumentException) {

                projects = new ArrayList<>();

                projectRoles.clear();

                projectProgress.clear();

                previousData.clear();

                tableModel.setRowCount(0);

                dataLoaded = false;
            }

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }

        updateActionButtons();
    }

    // Populates the table using loaded project data
    private void populateProjectTable() {

        tableModel.setRowCount(0);

        for (Project project : projects) {

            tableModel.addRow(new Object[]{
                    project.getProjectId(),
                    project.getProjectName(),
                    project.getStartDate().toString(),
                    project.getDueDate().toString(),
                    project.getStatus(),
                    projectRoles.get(project.getProjectId()),
                    projectProgress.getOrDefault(
                            project.getProjectId(), "-")
            });
        }
    }

    // Retrieves the selected project after table sorting
    private Project getSelectedProject() {

        int selectedRow =
                projectTable.getSelectedRow();

        if (selectedRow == -1) {

            return null;
        }

        int modelRow =
                projectTable.convertRowIndexToModel(
                        selectedRow);

        if (modelRow < 0
                || modelRow >= projects.size()) {

            return null;
        }

        return projects.get(modelRow);
    }

    // Enables actions according to project role and status
    private void updateActionButtons() {

        Project project = getSelectedProject();

        boolean selected = project != null;

        boolean isLead = selected
                && "Lead".equals(
                        projectRoles.get(
                                project.getProjectId()));

        boolean archived = selected
                && "Archived".equals(project.getStatus());

        createButton.setEnabled(loadSuccessful);

        viewButton.setEnabled(
                loadSuccessful && selected);

        editButton.setEnabled(
                loadSuccessful
                && isLead
                && !archived);

        archiveButton.setEnabled(
                loadSuccessful && isLead);

        String buttonText = archived
                ? "Restore Project"
                : "Archive Project";

        if (!buttonText.equals(archiveButton.getText())) {

            archiveButton.setText(buttonText);

            if (archived) {

                UITheme.stylePrimaryButton(archiveButton);

            } else {

                UITheme.styleDangerButton(archiveButton);
            }

            UITheme.adjustButtonSize(archiveButton);

            revalidate();

            repaint();
        }
    }

    // Opens the project creation or editing form
    private void openProjectForm(Project project) {

        if (!loadSuccessful) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        ProjectFormDialog dialog =
                new ProjectFormDialog(
                        owner, user, project);

        dialog.setVisible(true);

        loadProjects(true);
    }

    // Displays complete project information
    private void viewProject() {

        Project selectedProject =
                getSelectedProject();

        if (selectedProject == null
                || !loadSuccessful) {

            return;
        }

        try {

            Project project =
                    projectService.getProjectById(
                            selectedProject.getProjectId(),
                            user.getUserId());

            String role = projectService.getUserRole(
                    project.getProjectId(),
                    user.getUserId());

            String progress = getProgressText(
                    project.getProjectId(), role);

            String details =
                    "Project ID: " + project.getProjectId()
                    + "\nProject Name: "
                    + project.getProjectName()
                    + "\n\nDescription: "
                    + project.getDescription()
                    + "\n\nStart Date: "
                    + project.getStartDate()
                    + "\nDeadline: "
                    + project.getDueDate()
                    + "\nStatus: "
                    + project.getStatus()
                    + "\nYour Role: " + role;

            if ("Lead".equals(role)) {

                details += "\nProject Progress: " + progress;

            } else {

                details += "\nProject Progress: Lead only";
            }

            JTextArea detailsArea =
                    new JTextArea(details, 12, 40);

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
                    "Project Details",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load project details.", true);
        }
    }

    // Opens the selected project for editing
    private void editProject() {

        Project project = getSelectedProject();

        if (project != null
                && editButton.isEnabled()) {

            openProjectForm(project);
        }
    }

    // Archives or restores the selected project
    private void changeProjectStatus() {

        Project project = getSelectedProject();

        if (project == null
                || !archiveButton.isEnabled()) {

            return;
        }

        boolean archived =
                "Archived".equals(project.getStatus());

        String action = archived
                ? "Restore"
                : "Archive";

        int choice = JOptionPane.showConfirmDialog(
                this,
                action + " project \""
                        + project.getProjectName() + "\"?",
                "Confirm " + action,
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {

            return;
        }

        try {

            boolean updated;

            if (archived) {

                updated = projectService.restoreProject(
                        project.getProjectId(),
                        user.getUserId());

            } else {

                updated = projectService.archiveProject(
                        project.getProjectId(),
                        user.getUserId());
            }

            if (updated) {

                loadProjects(true);

            } else {

                showMessage(
                        "Unable to update project status.",
                        true);
            }

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Database operation failed.", true);
        }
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