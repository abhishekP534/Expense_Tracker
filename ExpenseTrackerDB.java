import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.sql.*;
import java.text.SimpleDateFormat;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ExpenseTrackerDB extends JFrame {
    private DefaultTableModel tableModel;
    private JTable expenseTable;
    private JTextField amountField, dateField, descField;
    private JComboBox<String> categoryBox;
    private JLabel totalTodayLabel, totalMonthLabel;

    private Connection conn;

    public ExpenseTrackerDB() {
        setTitle("Expense Tracker (DB Version)");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Connect DB
        connectDB();
        createTable();

        // Top form panel
        JPanel formPanel = new JPanel(new GridLayout(2, 6, 10, 10));
        amountField = new JTextField();
        categoryBox = new JComboBox<>(new String[]{"Food", "Travel", "Bills", "Shopping", "Other"});
        dateField = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date())); // Default today
        descField = new JTextField();

        JButton addBtn = new JButton("Add");
        addBtn.addActionListener(e -> addExpense());

        JButton updateBtn = new JButton("Update");
        updateBtn.addActionListener(e -> updateExpense());

        JButton deleteBtn = new JButton("Delete");
        deleteBtn.addActionListener(e -> deleteExpense());

        formPanel.add(new JLabel("Amount:"));
        formPanel.add(new JLabel("Category:"));
        formPanel.add(new JLabel("Date (yyyy-MM-dd):"));
        formPanel.add(new JLabel("Description:"));
        formPanel.add(new JLabel(""));
        formPanel.add(new JLabel(""));

        formPanel.add(amountField);
        formPanel.add(categoryBox);
        formPanel.add(dateField);
        formPanel.add(descField);
        formPanel.add(addBtn);
        formPanel.add(updateBtn);

        // Table setup
        String[] columns = {"ID", "Amount", "Category", "Date", "Description"};
        tableModel = new DefaultTableModel(columns, 0);
        expenseTable = new JTable(tableModel);
        expenseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(expenseTable), BorderLayout.CENTER);

        // When user selects a row, load data into form fields
        expenseTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && expenseTable.getSelectedRow() != -1) {
                int row = expenseTable.getSelectedRow();
                amountField.setText(expenseTable.getValueAt(row, 1).toString());
                categoryBox.setSelectedItem(expenseTable.getValueAt(row, 2).toString());
                dateField.setText(expenseTable.getValueAt(row, 3).toString());
                descField.setText(expenseTable.getValueAt(row, 4).toString());
            }
        });

        add(formPanel, BorderLayout.NORTH);

        // Bottom panel (totals + filter + delete button)
        JPanel bottomPanel = new JPanel(new BorderLayout());

        JPanel totalsPanel = new JPanel(new GridLayout(1, 2));
        totalTodayLabel = new JLabel("Today: 0");
        totalMonthLabel = new JLabel("This Month: 0");
        totalsPanel.add(totalTodayLabel);
        totalsPanel.add(totalMonthLabel);

        JPanel filterPanel = new JPanel();
        JComboBox<String> filterCategory = new JComboBox<>(new String[]{"All", "Food", "Travel", "Bills", "Shopping", "Other"});
        JTextField filterDate = new JTextField(10);
        JButton filterBtn = new JButton("Filter");
        filterBtn.addActionListener(e -> applyFilter(filterCategory.getSelectedItem().toString(), filterDate.getText()));
        filterPanel.add(new JLabel("Filter Category:"));
        filterPanel.add(filterCategory);
        filterPanel.add(new JLabel("Filter Date (yyyy-MM-dd):"));
        filterPanel.add(filterDate);
        filterPanel.add(filterBtn);
        filterPanel.add(deleteBtn); // Add Delete button here

        bottomPanel.add(totalsPanel, BorderLayout.NORTH);
        bottomPanel.add(filterPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);

        // Menu Bar
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem exportItem = new JMenuItem("Export to CSV");
        exportItem.addActionListener(e -> exportToCSV());
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exportItem);
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);

        loadExpenses();
        updateTotals();

        setVisible(true);
    }

    // Connect to SQLite DB
    private void connectDB() {
        try {
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection("jdbc:sqlite:expenses.db");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Database connection failed!");
            e.printStackTrace();
        }
    }

    // Create expenses table if not exists
    private void createTable() {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS expenses (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "amount REAL," +
                    "category TEXT," +
                    "date TEXT," +
                    "description TEXT)");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addExpense() {
        try {
            double amount = Double.parseDouble(amountField.getText());
            String category = categoryBox.getSelectedItem().toString();
            String date = dateField.getText();
            String desc = descField.getText();

            String sql = "INSERT INTO expenses (amount, category, date, description) VALUES (?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setDouble(1, amount);
            pstmt.setString(2, category);
            pstmt.setString(3, date);
            pstmt.setString(4, desc);
            pstmt.executeUpdate();

            clearFields();
            loadExpenses();
            updateTotals();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Invalid input. Please check fields.");
        }
    }

    private void updateExpense() {
        int row = expenseTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a row to update.");
            return;
        }

        try {
            int id = (int) expenseTable.getValueAt(row, 0);
            double amount = Double.parseDouble(amountField.getText());
            String category = categoryBox.getSelectedItem().toString();
            String date = dateField.getText();
            String desc = descField.getText();

            String sql = "UPDATE expenses SET amount=?, category=?, date=?, description=? WHERE id=?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setDouble(1, amount);
            pstmt.setString(2, category);
            pstmt.setString(3, date);
            pstmt.setString(4, desc);
            pstmt.setInt(5, id);
            pstmt.executeUpdate();

            clearFields();
            loadExpenses();
            updateTotals();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error updating expense.");
            e.printStackTrace();
        }
    }

    private void deleteExpense() {
        int row = expenseTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a row to delete.");
            return;
        }

        try {
            int id = (int) expenseTable.getValueAt(row, 0);
            String sql = "DELETE FROM expenses WHERE id=?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            pstmt.executeUpdate();

            clearFields();
            loadExpenses();
            updateTotals();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error deleting expense.");
            e.printStackTrace();
        }
    }

    private void clearFields() {
        amountField.setText("");
        dateField.setText(new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()));
        descField.setText("");
    }

    private void loadExpenses() {
        tableModel.setRowCount(0);
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM expenses")) {
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getDouble("amount"),
                        rs.getString("category"),
                        rs.getString("date"),
                        rs.getString("description")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateTotals() {
        double totalToday = 0, totalMonth = 0;
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        String month = today.substring(0, 7);

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM expenses")) {
            while (rs.next()) {
                double amt = rs.getDouble("amount");
                String d = rs.getString("date");
                if (d.equals(today)) totalToday += amt;
                if (d.startsWith(month)) totalMonth += amt;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        totalTodayLabel.setText("Today: " + totalToday);
        totalMonthLabel.setText("This Month: " + totalMonth);
    }

    private void applyFilter(String category, String date) {
        tableModel.setRowCount(0);
        try {
            String sql = "SELECT * FROM expenses WHERE 1=1";
            if (!category.equals("All")) sql += " AND category='" + category + "'";
            if (!date.isEmpty()) sql += " AND date='" + date + "'";

            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                tableModel.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getDouble("amount"),
                        rs.getString("category"),
                        rs.getString("date"),
                        rs.getString("description")
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void exportToCSV() {
        try (PrintWriter writer = new PrintWriter(new File("expenses.csv"))) {
            writer.println("ID,Amount,Category,Date,Description");
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT * FROM expenses");
            while (rs.next()) {
                writer.println(rs.getInt("id") + "," + rs.getDouble("amount") + "," +
                        rs.getString("category") + "," + rs.getString("date") + "," +
                        rs.getString("description"));
            }
            JOptionPane.showMessageDialog(this, "Exported to expenses.csv");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error exporting data.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ExpenseTrackerDB());
    }
}
