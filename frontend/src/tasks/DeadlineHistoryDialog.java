package tasks;

import components.UITheme;
import components.RefreshUtil;
import model.Task;
import model.User;
import model.DeadlineExtension;
import service.TaskDeadlineService;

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

// Displays the complete deadline extension history of a task
public class DeadlineHistoryDialog extends JDialog {

    private final User user;
    private final Task task;

    private final TaskDeadlineService deadlineService =
            new TaskDeadlineService();

    private List<DeadlineExtension> history =
            new ArrayList<>();

    private boolean dataLoaded = false;

    private final JLabel statisticsLabel = new JLabel(" ");
    private final JLabel messageLabel = new JLabel(" ");

    private final JTextArea reasonArea =
            new JTextArea(4, 30);

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[]{
                            "Extension No.",
                            "Assigned Member",
                            "Previous Deadline",
                            "New Deadline",
                            "Extended By",
                            "Extended At"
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

    public DeadlineHistoryDialog(
            Window owner, User user, Task task) {

        super(owner, ModalityType.APPLICATION_MODAL);

        this.user = user;
        this.task = task;

        setTitle("Deadline History");

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        setContentPane(createMainPanel());

        Dimension screen =
                Toolkit.getDefaultToolkit().getScreenSize();

        setSize(
                Math.min(1000, screen.width - 60),
                Math.min(650, screen.height - 100));

        setLocationRelativeTo(owner);

        refreshHistory(false);
    }

    // Creates the main dialog layout
    private JPanel createMainPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 15));

        panel.setBackground(UITheme.WHITE);

        panel.setBorder(
                new EmptyBorder(20, 25, 20, 25));

        panel.add(createHeaderPanel(), BorderLayout.NORTH);
        panel.add(createTablePanel(), BorderLayout.CENTER);
        panel.add(createBottomPanel(), BorderLayout.SOUTH);

        return panel;
    }

    // Displays task identification and deadline statistics
    private JPanel createHeaderPanel() {

        JPanel panel = new JPanel();

        panel.setLayout(
                new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.setOpaque(false);

        JLabel heading = new JLabel("Deadline History");

        heading.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 24));

        heading.setForeground(UITheme.TEXT);

        JLabel subtitle = new JLabel(
                "Task #" + task.getTaskNumber()
                + " - " + task.getTaskName());

        subtitle.setForeground(UITheme.SECONDARY_TEXT);

        statisticsLabel.setForeground(UITheme.TEXT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(12));
        panel.add(statisticsLabel);

        return panel;
    }

    // Creates the deadline extension history table
    private JPanel createTablePanel() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBackground(UITheme.WHITE);

        historyTable.setRowHeight(40);

        historyTable.setForeground(UITheme.TEXT);
        historyTable.setBackground(UITheme.WHITE);

        historyTable.setFillsViewportHeight(true);
        historyTable.setAutoCreateRowSorter(true);

        historyTable.setAutoResizeMode(
                JTable.AUTO_RESIZE_OFF);

        historyTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        historyTable.setShowVerticalLines(false);
        historyTable.setShowHorizontalLines(true);
        historyTable.setGridColor(UITheme.BORDER);

        historyTable.getTableHeader()
                .setReorderingAllowed(false);

        historyTable.getTableHeader().setPreferredSize(
                new Dimension(0, 40));

        historyTable.getTableHeader().setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 13));

        int[] columnWidths = {
                110, 150, 140, 140, 150, 190
        };

        for (int i = 0; i < columnWidths.length; i++) {

            historyTable.getColumnModel()
                    .getColumn(i)
                    .setPreferredWidth(columnWidths[i]);
        }

        historyTable.getSelectionModel()
                .addListSelectionListener(
                        e -> showSelectedReason());

        JScrollPane scrollPane =
                new JScrollPane(historyTable);

        scrollPane.setBorder(
                BorderFactory.createLineBorder(UITheme.BORDER));

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // Creates the reason section and action buttons
    private JPanel createBottomPanel() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 12));

        panel.setOpaque(false);

        JPanel reasonPanel = new JPanel(
                new BorderLayout(0, 8));

        reasonPanel.setOpaque(false);

        JLabel reasonLabel = new JLabel("Extension Reason");

        reasonLabel.setFont(
                new Font(UITheme.FONT_FAMILY, Font.BOLD, 14));

        reasonArea.setEditable(false);
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        reasonArea.setFont(
                new Font(UITheme.FONT_FAMILY, Font.PLAIN, 14));

        reasonArea.setText(
                "Select an extension record to view its reason.");

        reasonPanel.add(reasonLabel, BorderLayout.NORTH);

        reasonPanel.add(
                new JScrollPane(reasonArea),
                BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh");
        JButton closeButton = new JButton("Close");

        UITheme.styleSecondaryButton(refreshButton);
        UITheme.stylePrimaryButton(closeButton);

        refreshButton.addActionListener(
                e -> refreshHistory(true));

        closeButton.addActionListener(
                e -> dispose());

        JPanel actions = new JPanel(
                new BorderLayout(0, 8));

        actions.setOpaque(false);

        actions.add(messageLabel, BorderLayout.NORTH);

        actions.add(
                UITheme.createButtonPanel(
                        refreshButton, closeButton),
                BorderLayout.SOUTH);

        panel.add(reasonPanel, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    // Creates a snapshot for detecting history changes
    private Map<Integer, String> createSnapshot(
            List<DeadlineExtension> records) {

        Map<Integer, String> snapshot =
                new HashMap<>();

        for (DeadlineExtension record : records) {

            snapshot.put(
                    record.getExtensionId(),
                    record.getAssignedMember()
                    + "|" + record.getPreviousDueDate()
                    + "|" + record.getNewDueDate()
                    + "|" + record.getReason()
                    + "|" + record.getExtendedBy()
                    + "|" + record.getExtendedAt());
        }

        return snapshot;
    }

    // Loads deadline history and updates the displayed statistics
    private void refreshHistory(boolean manualRefresh) {

        Map<Integer, String> oldData =
                createSnapshot(history);

        try {

            int taskId = task.getTaskId();
            int userId = user.getUserId();

            Task currentTask = new service.TaskService()
                    .getTaskById(taskId, userId);

            List<DeadlineExtension> newHistory =
                    deadlineService.getDeadlineHistory(
                            taskId, userId);

            int memberExtensions =
                    deadlineService.getMemberExtensionCount(
                            taskId, userId);

            int violations =
                    deadlineService.getViolationCount(
                            taskId, userId);

            Map<Integer, String> newData =
                    createSnapshot(newHistory);

            boolean previouslyLoaded = dataLoaded;

            history = newHistory;

            populateHistoryTable();

            statisticsLabel.setText(
                    "<html>Original Deadline: "
                    + currentTask.getOriginalDueDate()
                    + " &nbsp; | &nbsp; Current Deadline: "
                    + currentTask.getDueDate()
                    + "<br>Total Extensions: "
                    + history.size()
                    + " &nbsp; | &nbsp; Current Assignee Extensions: "
                    + memberExtensions
                    + "<br>Recorded Missed Deadlines "
                    + "(Current Assignee): "
                    + violations
                    + "</html>");

            dataLoaded = true;

            if (manualRefresh && previouslyLoaded) {

                showMessage(
                        RefreshUtil.getRefreshMessage(
                                oldData, newData),
                        UITheme.SUCCESS);

            } else {

                showMessage(
                        history.isEmpty()
                                ? "No deadline extensions found."
                                : history.size()
                                  + " extension record(s) found.",
                        UITheme.SECONDARY_TEXT);
            }

        } catch (IllegalArgumentException e) {

            history = new ArrayList<>();

            dataLoaded = false;

            tableModel.setRowCount(0);

            statisticsLabel.setText(
                    "Deadline statistics unavailable.");

            reasonArea.setText("");

            showMessage(e.getMessage(), UITheme.ERROR);

        } catch (SQLException e) {

            showMessage(
                    RefreshUtil.getErrorMessage(),
                    UITheme.ERROR);
        }
    }

    // Populates extension records in chronological order
    private void populateHistoryTable() {

        tableModel.setRowCount(0);

        for (int i = 0; i < history.size(); i++) {

            DeadlineExtension record = history.get(i);

            tableModel.addRow(new Object[]{
                    i + 1,
                    record.getAssignedMember(),
                    record.getPreviousDueDate().toString(),
                    record.getNewDueDate().toString(),
                    record.getExtendedBy(),
                    record.getExtendedAt()
                            .format(DATE_TIME_FORMAT)
            });
        }

        if (history.isEmpty()) {

            reasonArea.setText(
                    "No extension records available.");

        } else {

            reasonArea.setText(
                    "Select an extension record to view its reason.");
        }
    }

    // Displays the full reason of the selected extension
    private void showSelectedReason() {

        int selectedRow = historyTable.getSelectedRow();

        if (selectedRow == -1) {

            reasonArea.setText(
                    "Select an extension record to view its reason.");

            return;
        }

        int modelRow =
                historyTable.convertRowIndexToModel(selectedRow);

        if (modelRow < 0 || modelRow >= history.size()) {

            return;
        }

        DeadlineExtension record = history.get(modelRow);

        reasonArea.setText(record.getReason());

        reasonArea.setCaretPosition(0);
    }

    // Displays operation messages
    private void showMessage(String message, Color color) {

        messageLabel.setText(message);
        messageLabel.setForeground(color);
    }
}