import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class FinanceGUI extends JFrame {
    private final FinanceManager manager = new FinanceManager();
    private final ReportGenerator reports = new ReportGenerator(manager);

    private final JLabel balanceLabel = new JLabel();
    private final JLabel incomeLabel = new JLabel();
    private final JLabel expenseLabel = new JLabel();
    private final DefaultTableModel transactionModel = new DefaultTableModel(
            new Object[]{"ID", "Type", "Description", "Category", "Amount (PHP)", "Date"}, 0) {
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable transactionTable = new JTable(transactionModel);
    private final DefaultTableModel incomeModel = new DefaultTableModel(
            new Object[]{"ID", "Description", "Category", "Amount (PHP)", "Date"}, 0) {
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable incomeTable = new JTable(incomeModel);
    private final DefaultTableModel expenseModel = new DefaultTableModel(
            new Object[]{"ID", "Description", "Category", "Amount (PHP)", "Date"}, 0) {
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable expenseTable = new JTable(expenseModel);
    private final DefaultTableModel budgetModel = new DefaultTableModel(
            new Object[]{"Category", "Limit (PHP)", "Month", "Spent (PHP)", "Remaining (PHP)", "Status"}, 0) {
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable budgetTable = new JTable(budgetModel);
    private final JTextField searchField = new JTextField(18);
    private final JTextArea reportArea = new JTextArea();
    private final JComboBox<String> categoryFilter = new JComboBox<String>(new String[]{"All", "Food", "Transportation", "Education", "Bills", "Shopping", "Healthcare", "Entertainment", "Salary", "Allowance", "Business", "Freelance", "Gift", "Investment Return", "Other"});
    private final JComboBox<String> reportMonth = new JComboBox<String>();

    public FinanceGUI() {
        setTitle("Personal Finance Tracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 520);
        setResizable(false);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBounds(10, 10, 765, 460);
        tabs.addTab("Dashboard", createDashboard());
        tabs.addTab("Transactions", createTransactions());
        tabs.addTab("Income", createTypePanel("Income"));
        tabs.addTab("Expenses", createTypePanel("Expense"));
        tabs.addTab("Budgets", createBudgets());
        tabs.addTab("Reports", createReports());

        getContentPane().setLayout(null);
        getContentPane().add(tabs);
        refreshAll();
    }

    // A small helper for the short instruction at the top of each page.
    private JLabel makeGuide(String text) {
        JLabel guide = new JLabel("<html>" + text + "</html>");
        guide.setBounds(20, 10, 700, 35);
        return guide;
    }

    private JPanel createDashboard() {
        JPanel panel = new JPanel();
        panel.setLayout(null);

        JLabel heading = new JLabel("Personal Finance Dashboard");
        heading.setFont(new Font("Arial", Font.BOLD, 22));
        heading.setBounds(25, 15, 400, 28);
        panel.add(heading);

        JLabel balanceTitle = new JLabel("BALANCE");
        JLabel incomeTitle = new JLabel("MONTHLY INCOME");
        JLabel expenseTitle = new JLabel("MONTHLY EXPENSES");
        balanceTitle.setBounds(35, 65, 180, 25);
        incomeTitle.setBounds(270, 65, 180, 25);
        expenseTitle.setBounds(505, 65, 200, 25);
        panel.add(balanceTitle);
        panel.add(incomeTitle);
        panel.add(expenseTitle);

        balanceLabel.setBounds(35, 95, 200, 35);
        incomeLabel.setBounds(270, 95, 200, 35);
        expenseLabel.setBounds(505, 95, 200, 35);
        balanceLabel.setFont(new Font("Arial", Font.BOLD, 20));
        incomeLabel.setFont(new Font("Arial", Font.BOLD, 20));
        expenseLabel.setFont(new Font("Arial", Font.BOLD, 20));
        panel.add(balanceLabel);
        panel.add(incomeLabel);
        panel.add(expenseLabel);

        JTextArea guide = new JTextArea(
                "INCOME - Add money you receive.\n"
                + "EXPENSES - Add money you spend.\n"
                + "BUDGETS - Set a monthly limit for each expense category.\n"
                + "TRANSACTIONS - Search and view all records.\n"
                + "REPORTS - View totals for all months or one month.\n\n"
                + "The system updates your balance and budget totals automatically.");
        guide.setEditable(false);
        guide.setLineWrap(true);
        guide.setWrapStyleWord(true);
        guide.setBounds(25, 155, 690, 190);
        panel.add(guide);
        return panel;
    }

    private JPanel createTransactions() {
        JPanel panel = new JPanel();
        panel.setLayout(null);
        panel.add(makeGuide("View all records. Search by word or filter by category."));

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setBounds(20, 55, 55, 25);
        searchField.setBounds(75, 55, 150, 25);
        JButton search = new JButton("Search");
        search.setBounds(230, 55, 85, 25);
        JButton showAll = new JButton("Show All");
        showAll.setBounds(320, 55, 90, 25);
        JLabel categoryLabel = new JLabel("Category:");
        categoryLabel.setBounds(425, 55, 65, 25);
        categoryFilter.setBounds(490, 55, 150, 25);

        panel.add(searchLabel);
        panel.add(searchField);
        panel.add(search);
        panel.add(showAll);
        panel.add(categoryLabel);
        panel.add(categoryFilter);

        transactionTable.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(transactionTable);
        scroll.setBounds(20, 90, 700, 300);
        panel.add(scroll);

        search.addActionListener(e -> applyTransactionFilters());
        categoryFilter.addActionListener(e -> applyTransactionFilters());
        showAll.addActionListener(e -> {
            searchField.setText("");
            categoryFilter.setSelectedItem("All");
            applyTransactionFilters();
        });
        return panel;
    }

    // Income and Expenses use the same simple screen.
    private JPanel createTypePanel(String type) {
        JPanel panel = new JPanel();
        panel.setLayout(null);

        JTable table;
        if (type.equals("Income")) {
            table = incomeTable;
            panel.add(makeGuide("Add, update, or delete money you receive."));
        } else {
            table = expenseTable;
            panel.add(makeGuide("Add, update, or delete money you spend."));
        }

        table.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBounds(20, 55, 700, 300);
        panel.add(scroll);

        JButton add = new JButton("Add " + type);
        JButton update = new JButton("Update Selected");
        JButton delete = new JButton("Delete Selected");
        add.setBounds(20, 370, 130, 30);
        update.setBounds(160, 370, 160, 30);
        delete.setBounds(330, 370, 150, 30);
        panel.add(add);
        panel.add(update);
        panel.add(delete);

        add.addActionListener(e -> showTransactionDialog(null, type));
        update.addActionListener(e -> {
            Transaction t = selectedTypeTransaction(table);
            if (t != null) showTransactionDialog(t, type);
        });
        delete.addActionListener(e -> deleteTypeTransaction(table));
        return panel;
    }

    private Transaction selectedTypeTransaction(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Select a record first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int id = Integer.parseInt(table.getModel().getValueAt(modelRow, 0).toString());
        return manager.findTransaction(id);
    }

    private void deleteTypeTransaction(JTable table) {
        Transaction t = selectedTypeTransaction(table);
        if (t == null) return;
        int answer = JOptionPane.showConfirmDialog(this, "Delete record " + t.getId() + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.deleteTransaction(t.getId());
            refreshAll();
            JOptionPane.showMessageDialog(this, "Record deleted.");
        }
    }

    private JPanel createBudgets() {
        JPanel panel = new JPanel();
        panel.setLayout(null);
        panel.add(makeGuide("Set a monthly limit and check spent, remaining, and status."));

        budgetTable.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(budgetTable);
        scroll.setBounds(20, 55, 700, 300);
        panel.add(scroll);

        JButton add = new JButton("Add Budget");
        JButton update = new JButton("Update Selected");
        JButton delete = new JButton("Delete Selected");
        add.setBounds(20, 370, 130, 30);
        update.setBounds(160, 370, 160, 30);
        delete.setBounds(330, 370, 150, 30);
        panel.add(add);
        panel.add(update);
        panel.add(delete);

        add.addActionListener(e -> showBudgetDialog());
        update.addActionListener(e -> updateSelectedBudget());
        delete.addActionListener(e -> deleteSelectedBudget());
        return panel;
    }

    private JPanel createReports() {
        JPanel panel = new JPanel();
        panel.setLayout(null);
        panel.add(makeGuide("View all saved months or choose one month. Generate or export a report."));

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(reportArea);
        scroll.setBounds(20, 55, 700, 275);
        panel.add(scroll);

        JLabel monthLabel = new JLabel("Month:");
        monthLabel.setBounds(20, 350, 50, 25);
        reportMonth.setBounds(70, 350, 130, 25);
        JButton generate = new JButton("Generate");
        JButton copy = new JButton("Copy");
        JButton export = new JButton("Export");
        generate.setBounds(220, 350, 100, 25);
        copy.setBounds(330, 350, 85, 25);
        export.setBounds(425, 350, 85, 25);
        panel.add(monthLabel);
        panel.add(reportMonth);
        panel.add(generate);
        panel.add(copy);
        panel.add(export);

        updateReportMonths();
        reportMonth.addActionListener(e -> refreshReport());
        generate.addActionListener(e -> refreshReport());
        copy.addActionListener(e -> {
            reportArea.selectAll();
            reportArea.copy();
            reportArea.setCaretPosition(0);
            JOptionPane.showMessageDialog(this, "Report copied.");
        });
        export.addActionListener(e -> exportReport());
        return panel;
    }

    private void showTransactionDialog(Transaction existing, String fixedType) {
        String descriptionText = "";
        String amountText = "";
        String dateText = LocalDate.now().toString();

        if (existing != null) {
            descriptionText = existing.getDescription();
            amountText = String.valueOf(existing.getAmount());
            dateText = existing.getDate().toString();
        }

        JTextField description = new JTextField(descriptionText, 18);
        JTextField amount = new JTextField(amountText, 18);
        JTextField date = new JTextField(dateText, 18);
        String transactionType = fixedType;
        if (existing != null) transactionType = existing.getType();
        if (transactionType == null) transactionType = "Expense";
        String[] categoryOptions;
        if (transactionType.equals("Income")) {
            categoryOptions = new String[]{"Salary", "Allowance", "Business", "Freelance", "Gift", "Investment Return", "Other"};
        } else {
            categoryOptions = new String[]{"Food", "Transportation", "Education", "Bills", "Shopping", "Healthcare", "Entertainment", "Other"};
        }
        JComboBox<String> category = new JComboBox<String>(categoryOptions);
        if (existing != null) {
            category.setSelectedItem(existing.getCategory());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Description (What is it for?):"));
        form.add(description);
        String categoryLabel;
        if (transactionType.equals("Income")) {
            categoryLabel = "Income Source:";
        } else {
            categoryLabel = "Expense Category:";
        }
        form.add(new JLabel(categoryLabel));
        form.add(category);
        form.add(new JLabel("Amount in PHP (Enter the value):")); form.add(amount);
        form.add(new JLabel("Date (YYYY-MM-DD):")); form.add(date);

        String dialogTitle;
        if (existing == null) {
            dialogTitle = "Add Transaction";
        } else {
            dialogTitle = "Update Transaction";
        }

        int answer = JOptionPane.showConfirmDialog(this, form, dialogTitle,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;
        try {
            double value = Double.parseDouble(amount.getText().trim());
            LocalDate transactionDate = LocalDate.parse(date.getText().trim());
            if (existing == null) {
                manager.addTransaction(transactionType, description.getText(),
                        (String) category.getSelectedItem(), value, transactionDate);
                JOptionPane.showMessageDialog(this, "Transaction added successfully.");
            } else {
                manager.updateTransaction(existing.getId(), transactionType,
                        description.getText(), (String) category.getSelectedItem(), value, transactionDate);
                JOptionPane.showMessageDialog(this, "Transaction updated successfully.");
            }
            refreshAll();
            if ("Expense".equals(transactionType)) {
                YearMonth spentMonth = YearMonth.from(transactionDate);
                for (Budget b : manager.getBudgets()) {
                    if (b.getCategory().equals(category.getSelectedItem())
                            && b.getMonth().equals(spentMonth.toString())) {
                        String alert = manager.getBudgetAlert(b, spentMonth);
                        if (alert.startsWith("OVER BUDGET") || alert.startsWith("WARNING")) {
                            JOptionPane.showMessageDialog(this, alert, "Budget Alert", JOptionPane.WARNING_MESSAGE);
                        }
                    }
                }
            }
        } catch (NumberFormatException ex) {
            showError("Amount must be a valid number.");
        } catch (DateTimeParseException ex) {
            showError("Date must use YYYY-MM-DD format and be a real date.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void showBudgetDialog() {
        JComboBox<String> category = new JComboBox<String>(
                new String[]{"Food", "Transportation", "Education", "Bills", "Shopping", "Healthcare", "Entertainment", "Other"});
        JTextField limit = new JTextField(12);
        JTextField month = new JTextField(YearMonth.now().toString(), 12);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Category (What will you limit?):"));
        form.add(category);
        form.add(new JLabel("Monthly limit in PHP:")); form.add(limit);
        form.add(new JLabel("Budget month (YYYY-MM):")); form.add(month);
        int answer = JOptionPane.showConfirmDialog(this, form, "Add / Update Budget",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;
        try {
            manager.saveBudget((String) category.getSelectedItem(), Double.parseDouble(limit.getText().trim()), month.getText().trim());
            refreshAll();
            YearMonth savedMonth = YearMonth.parse(month.getText().trim());
            double spent = manager.getCategoryExpense(category.getSelectedItem().toString(), savedMonth);
            double budgetLimit = Double.parseDouble(limit.getText().trim());
            if (spent > budgetLimit) {
                JOptionPane.showMessageDialog(this, "OVER BUDGET! " + category.getSelectedItem()
                        + " has spent " + FinanceManager.money(spent) + " but the limit is "
                        + FinanceManager.money(budgetLimit) + ".", "Budget Alert", JOptionPane.WARNING_MESSAGE);
            } else if (spent >= budgetLimit * 0.80) {
                JOptionPane.showMessageDialog(this, "WARNING! You have used at least 80% of this budget.",
                        "Budget Alert", JOptionPane.WARNING_MESSAGE);
            }
            JOptionPane.showMessageDialog(this, "Budget saved successfully.");
        } catch (NumberFormatException ex) {
            showError("Budget limit must be a valid number.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteSelectedBudget() {
        int row = budgetTable.getSelectedRow();
        if (row < 0) {
            showError("Select a budget first.");
            return;
        }
        row = budgetTable.convertRowIndexToModel(row);
        String category = budgetModel.getValueAt(row, 0).toString();
        String month = budgetModel.getValueAt(row, 2).toString();
        int answer = JOptionPane.showConfirmDialog(this, "Delete the " + category + " budget for " + month + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.deleteBudget(category, month);
            refreshAll();
            JOptionPane.showMessageDialog(this, "Budget deleted.");
        }
    }


    // Refresh the month choices whenever records or budgets change.
    private void updateReportMonths() {
        String selected = "All";
        if (reportMonth.getSelectedItem() != null) {
            selected = reportMonth.getSelectedItem().toString();
        }
        reportMonth.removeAllItems();
        reportMonth.addItem("All");
        ArrayList<String> months = new ArrayList<String>();
        for (Transaction t : manager.getTransactions()) {
            String value = YearMonth.from(t.getDate()).toString();
            if (!months.contains(value)) months.add(value);
        }
        for (Budget b : manager.getBudgets()) {
            if (!months.contains(b.getMonth())) months.add(b.getMonth());
        }
        java.util.Collections.sort(months, java.util.Collections.reverseOrder());
        for (String value : months) reportMonth.addItem(value);
        if (selected.equals("All") || !months.contains(selected)) reportMonth.setSelectedItem("All");
        else reportMonth.setSelectedItem(selected);
    }

    private void refreshAll() {
        updateReportMonths();
        refreshTransactions(manager.getTransactions());
        refreshTypeTables();
        refreshBudgets();
        refreshDashboard();
        refreshReport();
    }

    private void refreshTransactions(List<Transaction> list) {
        transactionModel.setRowCount(0);
        for (Transaction t : list) transactionModel.addRow(new Object[]{
                t.getId(), t.getType(), t.getDescription(), t.getCategory(),
                String.format("%.2f", t.getAmount()), t.getDate()});
    }

    private void refreshTypeTables() {
        incomeModel.setRowCount(0);
        expenseModel.setRowCount(0);
        for (Transaction t : manager.getTransactions()) {
            Object[] row = {t.getId(), t.getDescription(), t.getCategory(),
                    String.format("%.2f", t.getAmount()), t.getDate()};
            if (t.getType().equals("Income")) incomeModel.addRow(row);
            else expenseModel.addRow(row);
        }
    }

    private void refreshBudgets() {
        budgetModel.setRowCount(0);
        for (Budget b : manager.getBudgets()) {
            YearMonth budgetMonth = YearMonth.parse(b.getMonth());
            double spent = manager.getCategoryExpense(b.getCategory(), budgetMonth);
            double remaining = b.getLimit() - spent;
            String status;
            if (remaining < 0) status = "OVER BUDGET";
            else if (spent >= b.getLimit() * 0.80) status = "WARNING";
            else status = "WITHIN BUDGET";
            budgetModel.addRow(new Object[]{b.getCategory(), String.format("%.2f", b.getLimit()),
                    b.getMonth(), String.format("%.2f", spent), String.format("%.2f", remaining), status});
        }
    }

    private void refreshDashboard() {
        YearMonth month = YearMonth.now();
        double income = manager.getTotal("Income", month);
        double expenses = manager.getTotal("Expense", month);
        incomeLabel.setText(FinanceManager.money(income));
        expenseLabel.setText(FinanceManager.money(expenses));
        balanceLabel.setText(FinanceManager.money(income - expenses));
    }

    private void refreshReport() {
        if (reportMonth.getSelectedItem() == null) return;
        String selected = reportMonth.getSelectedItem().toString();
        YearMonth selectedMonth = null;
        if (!selected.equals("All")) {
            selectedMonth = YearMonth.parse(selected);
        }
        reportArea.setText(reports.createMonthlyReport(selectedMonth));
        reportArea.setCaretPosition(0);
    }


    private void applyTransactionFilters() {
        List<Transaction> list = manager.searchTransactions(searchField.getText());
        List<Transaction> filtered = new java.util.ArrayList<Transaction>();
        for (Transaction t : list) {
            boolean categoryOK = categoryFilter.getSelectedItem().equals("All")
                    || t.getCategory().equals(categoryFilter.getSelectedItem());
            if (categoryOK) filtered.add(t);
        }
        refreshTransactions(filtered);
    }

    private void updateSelectedBudget() {
        int row = budgetTable.getSelectedRow();
        if (row < 0) {
            showError("Select a budget first.");
            return;
        }
        row = budgetTable.convertRowIndexToModel(row);
        String categoryName = budgetModel.getValueAt(row, 0).toString();
        String monthName = budgetModel.getValueAt(row, 2).toString();
        JComboBox<String> category = new JComboBox<String>(
                new String[]{"Food", "Transportation", "Education", "Bills", "Shopping", "Healthcare", "Entertainment", "Other"});
        category.setSelectedItem(categoryName);
        JTextField limit = new JTextField(budgetModel.getValueAt(row, 1).toString(), 12);
        JTextField month = new JTextField(monthName, 12);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Category (What will you limit?):"));
        form.add(category);
        form.add(new JLabel("Monthly limit in PHP:")); form.add(limit);
        form.add(new JLabel("Budget month (YYYY-MM):")); form.add(month);
        int answer = JOptionPane.showConfirmDialog(this, form, "Update Budget",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            try {
                manager.updateBudget(categoryName, monthName, category.getSelectedItem().toString(),
                        Double.parseDouble(limit.getText().trim()), month.getText().trim());
                refreshAll();
                YearMonth updatedMonth = YearMonth.parse(month.getText().trim());
                double spent = manager.getCategoryExpense(category.getSelectedItem().toString(), updatedMonth);
                double limitValue = Double.parseDouble(limit.getText().trim());
                if (spent > limitValue) {
                    JOptionPane.showMessageDialog(this, "OVER BUDGET! " + category.getSelectedItem()
                            + " has spent " + FinanceManager.money(spent) + " but the limit is "
                            + FinanceManager.money(limitValue) + ".", "Budget Alert", JOptionPane.WARNING_MESSAGE);
                } else if (spent >= limitValue * 0.80) {
                    JOptionPane.showMessageDialog(this, "WARNING! You have used at least 80% of this budget.",
                            "Budget Alert", JOptionPane.WARNING_MESSAGE);
                }
                JOptionPane.showMessageDialog(this, "Budget updated.");
            } catch (NumberFormatException ex) {
                showError("Budget limit must be a valid number.");
            } catch (IllegalArgumentException ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void exportReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Monthly_Finance_Report.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (FileWriter writer = new FileWriter(chooser.getSelectedFile())) {
                writer.write(reportArea.getText());
                JOptionPane.showMessageDialog(this, "Report exported successfully.");
            } catch (IOException ex) {
                showError("Could not save the report.");
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / Operation Error", JOptionPane.ERROR_MESSAGE);
    }
}
