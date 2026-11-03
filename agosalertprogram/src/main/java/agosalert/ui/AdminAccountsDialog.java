package agosalert.ui;

import agosalert.model.User;
import agosalert.repository.UserRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

// gumawa ako ng sariling nyang page para dun sa burger menu incase na gusto mag delete ni admin ng acc for sakes lang nung delete sa CRUD
public class AdminAccountsDialog extends JDialog {
    private JTable table;
    private DefaultTableModel tableModel;
    private UserRepository userRepository;

    public AdminAccountsDialog(Frame parent, UserRepository userRepository) {
        super(parent, "AgosAlert — Admin Account Manager", true);
        this.userRepository = userRepository;

        setSize(650, 400);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 15));
        topPanel.setBackground(new Color(240, 244, 248));
        JLabel title = new JLabel("Registered User Management");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        topPanel.add(title);
        add(topPanel, BorderLayout.NORTH);

        // Table setup
        String[] columns = {"ID", "Username", "Password", "Role"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        loadUserData();

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(new EmptyBorder(10, 15, 10, 15));
        add(scrollPane, BorderLayout.CENTER);

        // Bottom Action Panel
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        bottomPanel.setBackground(new Color(240, 244, 248));

        JButton deleteBtn = new JButton("Delete Selected Account");
        deleteBtn.setBackground(new Color(220, 53, 69)); // Red warning accent
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);
        deleteBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow != -1) {
                String targetUser = (String) tableModel.getValueAt(selectedRow, 1);
                String role = (String) tableModel.getValueAt(selectedRow, 3);

                if ("ADMIN".equalsIgnoreCase(role) && "admin".equalsIgnoreCase(targetUser)) {
                    JOptionPane.showMessageDialog(this, "Cannot delete the primary system administrator account.", "Restricted", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete user: " + targetUser + "?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    boolean success = userRepository.deleteUser(targetUser);
                    if (success) {
                        JOptionPane.showMessageDialog(this, "User deleted successfully.");
                        loadUserData();
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to delete user.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a user from the table to delete.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            }
        });

        JButton closeBtn = new JButton("Close");
        closeBtn.setBackground(new Color(108, 117, 125));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setFocusPainted(false);
        closeBtn.addActionListener(e -> dispose());

        bottomPanel.add(deleteBtn);
        bottomPanel.add(closeBtn);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void loadUserData() {
        tableModel.setRowCount(0);
        List<User> users = userRepository.getAllUsers();
        for (User u : users) {
            tableModel.addRow(new Object[]{u.getId(), u.getUsername(), u.getPassword(), u.getRole()});
        }
    }
}
