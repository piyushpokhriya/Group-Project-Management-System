package members;

import components.UITheme;
import model.User;
import model.Project;
import model.ProjectMember;
import model.DisciplinaryAction;
import service.MemberAccountabilityService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Displays member accountability and disciplinary history
public class MemberAccountabilityDialog extends JDialog {

    private final User user;
    private final Project project;
    private final ProjectMember member;
    private final boolean canManage;

    private final MemberAccountabilityService accountabilityService =
            new MemberAccountabilityService();

    private List<DisciplinaryAction> actions =
            new ArrayList<>();

    private final JLabel statisticsLabel =
            new JLabel("Loading member details...");

    private final JLabel messageLabel =
            new JLabel(" ");

    private final JTextArea reasonArea =
            new JTextArea(4, 30);

    private final JComboBox<String> actionBox =
            new JComboBox<>();

    private final JButton actionButton =
            new JButton("Apply Action");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Action No.",
                            "Action Type",
                            "Related Task",
                            "Action By",
                            "Date & Time"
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

    private final JTable historyTable =
            new JTable(tableModel);

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, hh:mm a");

    public MemberAccountabilityDialog(
            Window owner,
            User user,
            Project project,
            ProjectMember member,
            boolean canManage) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.project = project;
        this.member = member;

        this.canManage = canManage
                && member.isActive()
                && !"Lead".equals(member.getRole())
                && "Active".equals(project.getStatus());

        setTitle("Member Accountability");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        configureDialogSize();

        setLocationRelativeTo(owner);

        refreshDetails();
    }

    // Adjusts dialog size according to screen dimensions
    private void configureDialogSize() {

        Rectangle screen = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();

        setSize(
                Math.min(950, screen.width - 50),
                Math.min(800, screen.height - 50));
    }

    // Creates the main dialog layout with scrollable content
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 12));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(20, 25, 20, 25));

        JPanel contentPanel = new JPanel(
                new BorderLayout(0, 15));

        contentPanel.setBackground(UITheme.WHITE);

        contentPanel.add(
                createHeaderPanel(), BorderLayout.NORTH);

        contentPanel.add(
                createHistoryPanel(), BorderLayout.CENTER);

        if (canManage) {

            contentPanel.add(
                    createActionPanel(), BorderLayout.SOUTH);
        }

        JScrollPane contentScroll =
                new JScrollPane(contentPanel);

        contentScroll.setBorder(null);

        contentScroll.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        contentScroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        contentScroll.getVerticalScrollBar()
                .setUnitIncrement(16);

        contentScroll.getViewport()
                .setBackground(UITheme.WHITE);

        panel.add(contentScroll, BorderLayout.CENTER);

        panel.add(createBottomPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays member information and accountability statistics
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading =
                new JLabel("Member Accountability");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Member #" + member.getMemberNumber()
                + " - " + member.getFullName()
                + " | " + project.getProjectName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        statisticsLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 14));

        statisticsLabel.setForeground(UITheme.TEXT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(15));
        panel.add(statisticsLabel);

        return panel;
    }

    // Creates the disciplinary history table and reason viewer
    private JPanel createHistoryPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JLabel heading =
                new JLabel("Disciplinary History");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));

        heading.setForeground(UITheme.TEXT);

        historyTable.setRowHeight(38);

        historyTable.setFillsViewportHeight(true);

        historyTable.setAutoCreateRowSorter(true);

        historyTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        historyTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        historyTable.getTableHeader()
                .setReorderingAllowed(false);

        historyTable.getTableHeader().setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        int[] columnWidths = {
                85, 180, 180, 150, 190
        };

        for (int i = 0; i < columnWidths.length; i++) {

            historyTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        JScrollPane tableScroll =
                new JScrollPane(historyTable);

        tableScroll.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        // Reserves sufficient space for the history table
        tableScroll.setPreferredSize(
                new Dimension(800, 190));

        tableScroll.setMinimumSize(
                new Dimension(300, 150));

        JTextArea historyReasonArea =
                new JTextArea(3, 30);

        historyReasonArea.setEditable(false);
        historyReasonArea.setLineWrap(true);
        historyReasonArea.setWrapStyleWord(true);

        historyReasonArea.setText(
                "Select a history record to view its reason.");

        historyTable.getSelectionModel()
                .addListSelectionListener(e -> {

                    if (e.getValueIsAdjusting()) {

                        return;
                    }

                    int selectedRow =
                            historyTable.getSelectedRow();

                    if (selectedRow == -1) {

                        historyReasonArea.setText(
                                "Select a history record to view its reason.");

                        return;
                    }

                    int modelRow =
                            historyTable.convertRowIndexToModel(
                                    selectedRow);

                    if (modelRow >= 0
                            && modelRow < actions.size()) {

                        historyReasonArea.setText(
                                actions.get(modelRow).getReason());

                        historyReasonArea.setCaretPosition(0);
                    }
                });

        JPanel reasonPanel = new JPanel(
                new BorderLayout(0, 5));

        reasonPanel.setOpaque(false);

        reasonPanel.add(
                new JLabel("Recorded Reason"),
                BorderLayout.NORTH);

        JScrollPane historyReasonScroll =
                new JScrollPane(historyReasonArea);

        historyReasonScroll.setPreferredSize(
                new Dimension(400, 65));

        reasonPanel.add(
                historyReasonScroll,
                BorderLayout.CENTER);

        panel.add(heading, BorderLayout.NORTH);

        panel.add(tableScroll, BorderLayout.CENTER);

        panel.add(reasonPanel, BorderLayout.SOUTH);

        return panel;
    }

    // Creates disciplinary action input controls
    private JPanel createActionPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading =
                new JLabel("Take Disciplinary Action");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 16));

        heading.setForeground(UITheme.TEXT);

        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        actionBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        actionBox.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 38));

        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        JScrollPane reasonScroll =
                new JScrollPane(reasonArea);

        reasonScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        reasonScroll.setPreferredSize(
                new Dimension(400, 75));

        reasonScroll.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 75));

        JLabel reasonLabel =
                new JLabel("Reason for Action");

        reasonLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(8));
        panel.add(actionBox);
        panel.add(Box.createVerticalStrut(8));
        panel.add(reasonLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(reasonScroll);

        return panel;
    }

    // Creates action, refresh and close buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 8));

        panel.setOpaque(false);

        JButton refreshButton =
                new JButton("Refresh");

        JButton closeButton =
                new JButton("Close");

        UITheme.stylePrimaryButton(actionButton);
        UITheme.styleSecondaryButton(refreshButton);
        UITheme.styleSecondaryButton(closeButton);

        actionButton.addActionListener(
                e -> applyAction());

        refreshButton.addActionListener(
                e -> refreshDetails());

        closeButton.addActionListener(
                e -> dispose());

        panel.add(messageLabel, BorderLayout.NORTH);

        if (canManage) {

            panel.add(
                    UITheme.createButtonPanel(
                            actionButton,
                            refreshButton,
                            closeButton),
                    BorderLayout.SOUTH);

        } else {

            panel.add(
                    UITheme.createButtonPanel(
                            refreshButton,
                            closeButton),
                    BorderLayout.SOUTH);
        }

        return panel;
    }

    // Loads accountability statistics and disciplinary history
    private void refreshDetails() {

        actionButton.setEnabled(false);

        try {

            int projectId = project.getProjectId();
            int memberId = member.getMemberId();
            int userId = user.getUserId();

            List<DisciplinaryAction> newActions =
                    accountabilityService.getActionHistory(
                            projectId, memberId, userId);

            int violations =
                    accountabilityService.getViolationCount(
                            projectId, memberId, userId);

            boolean restricted =
                    accountabilityService.isAssignmentRestricted(
                            projectId, memberId, userId);

            String status =
                    accountabilityService.getAccountabilityStatus(
                            projectId, memberId, userId);

            int warnings = 0;
            int finalWarnings = 0;

            for (DisciplinaryAction action : newActions) {

                if ("Warning".equals(action.getActionType())) {

                    warnings++;

                } else if ("Final Warning".equals(
                        action.getActionType())) {

                    finalWarnings++;
                }
            }

            statisticsLabel.setText(
                    "<html>"
                    + "Recorded Missed Deadlines: <b>"
                    + violations + "</b>"
                    + " &nbsp; | &nbsp; Warnings: <b>"
                    + warnings + "</b>"
                    + " &nbsp; | &nbsp; Final Warnings: <b>"
                    + finalWarnings + "</b>"
                    + "<br>Assignment Restricted: <b>"
                    + (restricted ? "Yes" : "No")
                    + "</b>"
                    + "<br>Accountability Status: <b>"
                    + status + "</b>"
                    + "</html>");

            actions = newActions;

            populateHistoryTable();

            boolean actionAllowed = canManage
                    && !"Removed from Project".equals(status);

            if (actionAllowed) {

                loadAvailableActions(restricted);
            }

            actionButton.setEnabled(actionAllowed);

            actionBox.setEnabled(actionAllowed);

            reasonArea.setEnabled(actionAllowed);

            showMessage(
                    actions.size()
                    + " disciplinary record(s) found.",
                    false);

        } catch (IllegalArgumentException e) {

            actions.clear();

            tableModel.setRowCount(0);

            statisticsLabel.setText(
                    "Member details unavailable.");

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Unable to load accountability details.",
                    true);
        }
    }

    // Populates the disciplinary history table
    private void populateHistoryTable() {

        tableModel.setRowCount(0);

        for (int i = 0; i < actions.size(); i++) {

            DisciplinaryAction action = actions.get(i);

            String relatedTask =
                    action.getTaskNumber() == null
                            ? "General"
                            : "#" + action.getTaskNumber()
                              + " - " + action.getTaskName();

            tableModel.addRow(new Object[]{
                    i + 1,
                    action.getActionType(),
                    relatedTask,
                    action.getActionBy(),
                    action.getActionAt().format(dateFormatter)
            });
        }
    }

    // Displays actions according to current restriction status
    private void loadAvailableActions(boolean restricted) {

        actionBox.removeAllItems();

        actionBox.addItem("Select Action");
        actionBox.addItem("Warning");
        actionBox.addItem("Final Warning");

        if (restricted) {

            actionBox.addItem("Restriction Removed");

        } else {

            actionBox.addItem("Assignment Restriction");
        }

        actionBox.addItem("Project Removal");
    }

    // Validates and records the selected disciplinary action
    private void applyAction() {

        if (!canManage || !actionButton.isEnabled()) {

            return;
        }

        String actionType =
                (String) actionBox.getSelectedItem();

        String reason =
                reasonArea.getText().trim();

        if (actionType == null
                || "Select Action".equals(actionType)) {

            showMessage(
                    "Please select a disciplinary action.",
                    true);

            return;
        }

        if (reason.isEmpty()) {

            showMessage(
                    "Please enter a reason for this action.",
                    true);

            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Apply " + actionType + " to "
                + member.getFullName() + "?",
                "Confirm Disciplinary Action",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {

            return;
        }

        try {

            boolean saved =
                    accountabilityService.takeAction(
                            project.getProjectId(),
                            member.getMemberId(),
                            null,
                            user.getUserId(),
                            actionType,
                            reason);

            if (saved) {

                reasonArea.setText("");

                refreshDetails();

                JOptionPane.showMessageDialog(
                        this,
                        "Disciplinary action recorded successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                if ("Project Removal".equals(actionType)) {

                    dispose();
                }

            } else {

                showMessage(
                        "Unable to record disciplinary action.",
                        true);
            }

        } catch (IllegalArgumentException e) {

            showMessage(e.getMessage(), true);

        } catch (SQLException e) {

            showMessage(
                    "Database operation failed.",
                    true);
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