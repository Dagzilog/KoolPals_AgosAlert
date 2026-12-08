package agosalert.ui;

import agosalert.model.AdminReport;
import agosalert.model.WeatherAlert.Level;
import agosalert.repository.ReportRepository;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AdminReportsDialog extends AuthKit.GlassDialog {

    private final ReportRepository reportRepository;
    private final String author;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Date", "Window", "Level", "Title", "Author"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private List<AdminReport> items = new ArrayList<>();

    private int editingId = 0;
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JCheckBox allDayBox = new JCheckBox("All day", true);
    private final JTextField startField = new JTextField("08:00");
    private final JTextField endField = new JTextField("17:00");
    private final JComboBox<Level> levelBox = new JComboBox<>(Level.values());
    private final JTextField titleField = new JTextField();
    private final JTextArea messageArea = new JTextArea(3, 24);
    private final JLabel status = AuthKit.statusLabel();
    private boolean changed;

    private AdminReportsDialog(Frame parent, ReportRepository reportRepository, String author, LocalDate initialDate) {
        super(parent, "AgosAlert — Manage Weather Reports", 680, 620);
        this.reportRepository = reportRepository;
        this.author = (author == null || author.isBlank()) ? "admin" : author;
        if (initialDate != null) dateField.setText(initialDate.toString());

        addHeading("Weather Reports Editor", "Create, update, or remove custom reports shown to users");

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedIntoForm();
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(580, 145));
        tableScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 145));
        tableScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(tableScroll);
        content.add(Box.createVerticalStrut(10));

        JPanel metaRow = new JPanel(new GridLayout(1, 4, 8, 0));
        metaRow.setOpaque(false);
        metaRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        metaRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        metaRow.add(miniCol("DATE (YYYY-MM-DD)", AuthKit.field(dateField)));
        metaRow.add(miniCol("LEVEL", levelBox));
        metaRow.add(miniCol("START (HH:MM)", AuthKit.field(startField)));
        metaRow.add(miniCol("END (HH:MM)", AuthKit.field(endField)));
        content.add(metaRow);

        allDayBox.setOpaque(false);
        allDayBox.setForeground(AuthKit.TEXT);
        allDayBox.setFont(new Font("SansSerif", Font.PLAIN, 12));
        allDayBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        allDayBox.addActionListener(e -> updateTimeFieldsState());
        updateTimeFieldsState();
        content.add(allDayBox);
        content.add(Box.createVerticalStrut(6));

        addField("Report Title", AuthKit.field(titleField));

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        JScrollPane msgScroll = new JScrollPane(messageArea);
        msgScroll.setPreferredSize(new Dimension(580, 66));
        msgScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        addField("Report Details / Advisory", msgScroll);

        content.add(status);
        content.add(Box.createVerticalStrut(6));

        GlassButton newBtn = new GlassButton("New");
        GlassButton saveBtn = new GlassButton("Save Report");
        GlassButton delBtn = new GlassButton("Delete");
        GlassButton closeBtn = new GlassButton("Done");

        newBtn.addActionListener(e -> clearForm());
        saveBtn.addActionListener(e -> saveReport());
        delBtn.addActionListener(e -> deleteSelected());
        closeBtn.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new GridLayout(1, 4, 10, 0));
        actions.setOpaque(false);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(newBtn);
        actions.add(saveBtn);
        actions.add(delBtn);
        actions.add(closeBtn);
        content.add(actions);

        refreshTable();
        setLocationRelativeTo(parent);
    }

    private JPanel miniCol(String caption, JComponent comp) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = AuthKit.label(caption, Font.BOLD, 10, AuthKit.MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(3));
        p.add(comp);
        return p;
    }

    private void updateTimeFieldsState() {
        boolean customTime = !allDayBox.isSelected();
        startField.setEnabled(customTime);
        endField.setEnabled(customTime);
    }

    private void refreshTable() {
        items = reportRepository.getAll();
        tableModel.setRowCount(0);
        for (AdminReport r : items) {
            tableModel.addRow(new Object[]{
                    r.id(), r.date(), r.timeLabel(), r.level().label, r.title(), r.author()
            });
        }
    }

    private void loadSelectedIntoForm() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= items.size()) return;
        AdminReport r = items.get(row);
        editingId = r.id();
        dateField.setText(r.date().toString());
        allDayBox.setSelected(r.allDay());
        startField.setText(r.start() != null ? r.start().toString() : "08:00");
        endField.setText(r.end() != null ? r.end().toString() : "17:00");
        levelBox.setSelectedItem(r.level());
        titleField.setText(r.title());
        messageArea.setText(r.message());
        updateTimeFieldsState();
    }

    private void clearForm() {
        editingId = 0;
        table.clearSelection();
        allDayBox.setSelected(true);
        startField.setText("08:00");
        endField.setText("17:00");
        levelBox.setSelectedItem(Level.YELLOW);
        titleField.setText("");
        messageArea.setText("");
        updateTimeFieldsState();
        AuthKit.showStatus(status, "Ready to create a new report.", true);
    }

    private void saveReport() {
        String title = titleField.getText().trim();
        String msg = messageArea.getText().trim();
        if (title.isEmpty() || msg.isEmpty()) {
            AuthKit.showStatus(status, "Title and report details are required.", false);
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            AuthKit.showStatus(status, "Invalid date format. Use YYYY-MM-DD.", false);
            return;
        }
        LocalTime start = null;
        LocalTime end = null;
        boolean allDay = allDayBox.isSelected();
        if (!allDay) {
            try {
                start = LocalTime.parse(startField.getText().trim());
                end = LocalTime.parse(endField.getText().trim());
                if (!end.isAfter(start)) {
                    AuthKit.showStatus(status, "End time must be after start time.", false);
                    return;
                }
            } catch (DateTimeParseException ex) {
                AuthKit.showStatus(status, "Invalid time format. Use HH:MM (e.g., 08:00).", false);
                return;
            }
        }

        AdminReport report = new AdminReport(
                editingId, date, allDay, start, end,
                (Level) levelBox.getSelectedItem(), title, msg, author
        );
        if (reportRepository.save(report)) {
            changed = true;
            refreshTable();
            clearForm();
            AuthKit.showStatus(status, "Report saved to database.", true);
        } else {
            AuthKit.showStatus(status, "Failed to save report.", false);
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= items.size()) {
            AuthKit.showStatus(status, "Select a report row first to delete.", false);
            return;
        }
        AdminReport r = items.get(row);
        if (reportRepository.delete(r.id())) {
            changed = true;
            refreshTable();
            clearForm();
            AuthKit.showStatus(status, "Report #" + r.id() + " deleted.", true);
        } else {
            AuthKit.showStatus(status, "Failed to delete report.", false);
        }
    }

    public static boolean open(Frame parent, ReportRepository reportRepository, String author, LocalDate initialDate) {
        AdminReportsDialog dlg = new AdminReportsDialog(parent, reportRepository, author, initialDate);
        dlg.setVisible(true);
        return dlg.changed;
    }
}