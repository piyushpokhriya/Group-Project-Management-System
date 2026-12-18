package members;

import components.UITheme;
import components.RefreshUtil;
import model.Project;
import model.ProjectMember;
import model.User;
import service.ProjectService;
import service.ProjectMemberService;
import service.MemberAccountabilityService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Displays and manages project team members
public class TeamMembersPanel extends JPanel {

    private final User user;

    private final ProjectService projectService =
            new ProjectService();

    private final ProjectMemberService memberService =
            new ProjectMemberService();

    private final MemberAccountabilityService accountabilityService =
            new MemberAccountabilityService();

    private List<ProjectMember> members =
            new ArrayList<>();

    private Map<Integer, String> previousData =
            new HashMap<>();

    private Map<Integer, String> restrictionStatuses =
            new HashMap<>();

    private int loadedProjectId = -1;

    private boolean loadingProjects = false;

    private boolean loadSuccessful = false;

    private boolean canManage = false;

    private boolean isLead = false;

    private final JComboBox<Project> projectComboBox =
            new JComboBox<>();

    private final JButton addButton =
            new JButton("Add Member");

    private final JButton removeButton =
            new JButton("Remove Member");

    private final JButton accountabilityButton =
            new JButton("Accountability");

    private final JButton workloadButton =
            new JButton("View Workload");

    private final JLabel messageLabel =
            new JLabel(" ");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Member No.",
                            "Full Name",
                            "Email",
                            "Role",
                            "Status",
                            "Assignment Status",
                            "Joined Date"
                    }, 0) {

                @Override
                public boolean isCellEditable(
                        int row, int column) {

                    return false;
                }

                @Override
                public Class<?> getColumnClass(int column) {

                    return column == 0
                            ? Integer.class
                            : String.class;
                }
            };

    private final JTable memberTable =
            new JTable(tableModel);

    public TeamMembersPanel(User user) {

        this.user = user;

        setLayout(new BorderLayout(0, 20));

        setBackground(UITheme.BACKGROUND);

        setBorder(new EmptyBorder(25, 25, 25, 25));

        add(createHeaderPanel(), BorderLayout.NORTH);

        add(createTablePanel(), BorderLayout.CENTER);

        add(createBottomPanel(), BorderLayout.SOUTH);

        updateActionButtons();
    }

    // Creates the heading and project selection controls
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 18));

        panel.setOpaque(false);

        JPanel headingPanel = new JPanel();

        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS));

        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("Team Members");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 28));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Manage project members and their roles.");

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        headingPanel.add(heading);

        headingPanel.add(Box.createVerticalStrut(6));

        headingPanel.add(subtitle);

        panel.add(headingPanel, BorderLayout.NORTH);

        JPanel controls = new JPanel(
                new BorderLayout(10, 0));

        controls.setOpaque(false);

        JPanel projectPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));

        projectPanel.setOpaque(false);

        JLabel projectLabel =
                new JLabel("Select Project:");

        projectLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        configureProjectComboBox();

        projectComboBox.setPreferredSize(
                new Dimension(260, 40));

        projectComboBox.addActionListener(e -> {

            if (!loadingProjects) {

                refreshMembers(false);
            }
        });

        projectPanel.add(projectLabel);

        projectPanel.add(projectComboBox);

        UITheme.stylePrimaryButton(addButton);

        addButton.addActionListener(e -> addMember());

        controls.add(projectPanel, BorderLayout.CENTER);

        controls.add(addButton, BorderLayout.EAST);

        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    // Displays project names and status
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
                                list, value, index,
                                isSelected, cellHasFocus);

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

    // Creates the read-only team members table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBackground(UITheme.WHITE);

        memberTable.setRowHeight(42);

        memberTable.setBackground(UITheme.WHITE);

        memberTable.setForeground(UITheme.TEXT);

        memberTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        memberTable.setFillsViewportHeight(true);

        memberTable.setAutoCreateRowSorter(true);

        memberTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        memberTable.setShowVerticalLines(false);

        memberTable.setShowHorizontalLines(true);

        memberTable.setGridColor(UITheme.BORDER);

        memberTable.getTableHeader()
                .setReorderingAllowed(false);

        memberTable.getTableHeader().setPreferredSize(
                new Dimension(0, 40));

        memberTable.getTableHeader().setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        int[] columnWidths = {
                90, 180, 240, 100, 100, 160, 130
        };

        for (int i = 0; i < columnWidths.length; i++) {

            memberTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        memberTable.getSelectionModel()
                .addListSelectionListener(
                        e -> updateActionButtons());

        JScrollPane scrollPane =
                new JScrollPane(memberTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        scrollPane.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Creates reusable member action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JButton refreshButton = new JButton("Refresh");

        UITheme.styleDangerButton(removeButton);

        UITheme.styleSecondaryButton(accountabilityButton);

        UITheme.styleSecondaryButton(workloadButton);

        UITheme.styleSecondaryButton(refreshButton);

        removeButton.addActionListener(
                e -> removeMember());

        accountabilityButton.addActionListener(
                e -> openAccountabilityDialog());

        workloadButton.addActionListener(
                e -> openWorkloadDialog());

        refreshButton.addActionListener(
                e -> loadProjects(true));

        JPanel buttons = UITheme.createButtonPanel(
                removeButton,
                accountabilityButton,
                workloadButton,
                refreshButton
        );

        panel.add(messageLabel, BorderLayout.NORTH);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    // Refreshes projects when the module is opened
    public void refreshProjects() {

        loadProjects(false);
    }

    // Loads projects and preserves the selected project
    private void loadProjects(boolean manualRefresh) {

        Project selectedProject =
                (Project) projectComboBox.getSelectedItem();

        int selectedProjectId = selectedProject == null
                ? -1
                : selectedProject.getProjectId();

        try {

            List<Project> projects =
                    projectService.getUserProjects(
                            user.getUserId());

            loadingProjects = true;

            projectComboBox.removeAllItems();

            for (Project project : projects) {

                projectComboBox.addItem(project);

                if (project.getProjectId()
                        == selectedProjectId) {

                    projectComboBox.setSelectedItem(project);
                }
            }

        } catch (SQLException | IllegalArgumentException e) {

            loadSuccessful = false;

            canManage = false;

            isLead = false;

            showMessage(
                    RefreshUtil.getErrorMessage(), true);

            updateActionButtons();

            return;

        } finally {

            loadingProjects = false;
        }

        refreshMembers(manualRefresh);
    }

    // Clears previously loaded member data
    private void clearMemberData() {

        members = new ArrayList<>();

        previousData.clear();

        restrictionStatuses.clear();

        loadedProjectId = -1;

        loadSuccessful = false;

        canManage = false;

        isLead = false;

        tableModel.setRowCount(0);
    }

    // Loads restriction statuses according to user permissions
    private Map<Integer, String> loadRestrictionStatuses(
            int projectId,
            List<ProjectMember> memberList,
            boolean leadAccess) throws SQLException {

        Map<Integer, String> statuses =
                new HashMap<>();

        for (ProjectMember member : memberList) {

            String status = "-";

            boolean canView = leadAccess
                    || member.getUserId() == user.getUserId();

            if (canView && member.isActive()) {

                boolean restricted =
                        accountabilityService.isAssignmentRestricted(
                                projectId,
                                member.getMemberId(),
                                user.getUserId());

                status = restricted
                        ? "Restricted"
                        : "Allowed";
            }

            statuses.put(member.getMemberId(), status);
        }

        return statuses;
    }

    // Creates a snapshot for detecting member changes
    private Map<Integer, String> createSnapshot(
            List<ProjectMember> memberList,
            Map<Integer, String> statuses) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (ProjectMember member : memberList) {

            String details =
                    member.getMemberNumber()
                    + "|" + member.getFullName().length()
                    + ":" + member.getFullName()
                    + "|" + member.getEmail()
                    + "|" + member.getRole()
                    + "|" + member.isActive()
                    + "|" + member.getJoinedAt()
                    + "|" + statuses.getOrDefault(
                            member.getMemberId(), "-");

            snapshot.put(
                    member.getMemberId(), details);
        }

        return snapshot;
    }

    // Reloads members and compares refreshed data
    private void refreshMembers(boolean manualRefresh) {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        loadSuccessful = false;

        canManage = false;

        isLead = false;

        updateActionButtons();

        if (project == null) {

            clearMemberData();

            showMessage("No project selected.", false);

            updateActionButtons();

            return;
        }

        boolean sameProject =
                loadedProjectId == project.getProjectId();

        try {

            String role = projectService.getUserRole(
                    project.getProjectId(),
                    user.getUserId());

            boolean leadAccess = "Lead".equals(role);

            List<ProjectMember> newMembers =
                    memberService.getProjectMembers(
                            project.getProjectId(),
                            user.getUserId());

            Map<Integer, String> newStatuses =
                    loadRestrictionStatuses(
                            project.getProjectId(),
                            newMembers,
                            leadAccess);

            Map<Integer, String> newData =
                    createSnapshot(
                            newMembers, newStatuses);

            members = newMembers;

            restrictionStatuses = newStatuses;

            populateMemberTable();

            if (manualRefresh && sameProject) {

                showMessage(
                        RefreshUtil.getRefreshMessage(
                                previousData, newData),
                        false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else if (manualRefresh) {

                showMessage(
                        "Refreshed successfully. "
                        + members.size()
                        + " member record(s) found. | "
                        + RefreshUtil.getRefreshTime(),
                        false);

                messageLabel.setForeground(UITheme.SUCCESS);

            } else {

                showMemberCount();
            }

            previousData = newData;

            loadedProjectId = project.getProjectId();

            loadSuccessful = true;

            isLead = leadAccess;

            canManage = isLead
                    && "Active".equals(project.getStatus());

        } catch (SQLException | IllegalArgumentException e) {

            // Preserves old data only for the same project
            if (!sameProject
                    || e instanceof IllegalArgumentException) {

                clearMemberData();
            }

            showMessage(
                    RefreshUtil.getErrorMessage(), true);
        }

        updateActionButtons();
    }

    // Displays active and removed member counts
    private void showMemberCount() {

        int activeMembers = 0;

        int removedMembers = 0;

        for (ProjectMember member : members) {

            if (member.isActive()) {

                activeMembers++;

            } else {

                removedMembers++;
            }
        }

        showMessage(
                activeMembers + " active member(s), "
                + removedMembers + " removed member(s).",
                false);
    }

    // Populates the table using project-specific member numbers
    private void populateMemberTable() {

        tableModel.setRowCount(0);

        for (ProjectMember member : members) {

            tableModel.addRow(new Object[]{
                    member.getMemberNumber(),
                    member.getFullName(),
                    member.getEmail(),
                    member.getRole(),
                    member.isActive()
                            ? "Active"
                            : "Removed",
                    restrictionStatuses.getOrDefault(
                            member.getMemberId(), "-"),
                    member.getJoinedAt() == null
                            ? "-"
                            : member.getJoinedAt()
                                    .format(DATE_FORMAT)
            });
        }
    }

    // Retrieves the selected member after table sorting
    private ProjectMember getSelectedMember() {

        int selectedRow = memberTable.getSelectedRow();

        if (selectedRow == -1) {

            return null;
        }

        int modelRow =
                memberTable.convertRowIndexToModel(
                        selectedRow);

        if (modelRow < 0
                || modelRow >= members.size()) {

            return null;
        }

        return members.get(modelRow);
    }

    // Enables actions according to role and member status
    private void updateActionButtons() {

        ProjectMember member = getSelectedMember();

        addButton.setEnabled(
                loadSuccessful && canManage);

        boolean removable = member != null
                && member.isActive()
                && !"Lead".equals(member.getRole())
                && member.getUserId() != user.getUserId();

        removeButton.setEnabled(
                loadSuccessful
                && canManage
                && removable);

        boolean canViewMemberDetails = member != null
                && (isLead
                    || member.getUserId() == user.getUserId());

        accountabilityButton.setEnabled(
                loadSuccessful && canViewMemberDetails);

        workloadButton.setEnabled(
                loadSuccessful && canViewMemberDetails);
    }

    // Opens the add member dialog
    private void addMember() {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        if (project == null
                || !canManage
                || !loadSuccessful) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        AddMemberDialog dialog =
                new AddMemberDialog(
                        owner, user, project);

        dialog.setVisible(true);

        refreshMembers(true);
    }

    // Opens disciplinary history and accountability controls
    private void openAccountabilityDialog() {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        ProjectMember member = getSelectedMember();

        if (project == null
                || member == null
                || !accountabilityButton.isEnabled()) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        MemberAccountabilityDialog dialog =
                new MemberAccountabilityDialog(
                        owner,
                        user,
                        project,
                        member,
                        canManage);

        dialog.setVisible(true);

        refreshMembers(true);
    }

    // Opens the workload and weighted progress dialog
    private void openWorkloadDialog() {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        ProjectMember member = getSelectedMember();

        if (project == null
                || member == null
                || !workloadButton.isEnabled()) {

            return;
        }

        Window owner =
                SwingUtilities.getWindowAncestor(this);

        MemberWorkloadDialog dialog =
                new MemberWorkloadDialog(
                        owner,
                        user,
                        project,
                        member);

        dialog.setVisible(true);
    }

    // Removes the selected member from the project
    private void removeMember() {

        Project project =
                (Project) projectComboBox.getSelectedItem();

        ProjectMember member = getSelectedMember();

        if (project == null
                || member == null
                || !removeButton.isEnabled()) {

            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove "
                        + member.getFullName()
                        + " from this project?",
                "Confirm Member Removal",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {

            return;
        }

        try {

            boolean removed = memberService.removeMember(
                    project.getProjectId(),
                    member.getUserId(),
                    user.getUserId());

            if (removed) {

                refreshMembers(true);

                if (loadSuccessful) {

                    showMessage(
                            "Member removed successfully. | "
                            + RefreshUtil.getRefreshTime(),
                            false);

                    messageLabel.setForeground(UITheme.SUCCESS);
                }

            } else {

                showMessage(
                        "Unable to remove member.", true);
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