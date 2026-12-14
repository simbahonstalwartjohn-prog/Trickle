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
    private static final String[] INCOME_CATEGORIES = {
        "Salary", "Allowance", "Business", "Freelance", "Gift", "Investment Return", "Other"
    };
    private static final String[] EXPENSE_CATEGORIES = {
        "Food", "Transportation", "Education", "Bills", "Shopping", "Healthcare", "Entertainment", "Other"
    };
    private final FinanceManager manager = new FinanceManager();
    private final ReportGenerator reports = new ReportGenerator(manager);
    private final JLabel balanceLabel = new JLabel();
    private final JLabel incomeLabel = new JLabel();
    private final JLabel expenseLabel = new JLabel();
    private final DefaultTableModel transactionModel = createTableModel(new Object[] {"ID", "Type", "Description", "Category", "Amount (PHP)", "Date"});
    private final JTable transactionTable = new JTable(transactionModel);
    private final DefaultTableModel incomeModel = createTableModel(new Object[] {"ID", "Description", "Category", "Amount (PHP)", "Date"});
    private final JTable incomeTable = new JTable(incomeModel);
    private final DefaultTableModel expenseModel = createTableModel(new Object[] {"ID", "Description", "Category", "Amount (PHP)", "Date"});
    private final JTable expenseTable = new JTable(expenseModel);
    private final DefaultTableModel budgetModel = createTableModel(new Object[] {"Category", "Limit (PHP)", "Month", "Spent (PHP)", "Remaining (PHP)", "Status"});
    private final JTable budgetTable = new JTable(budgetModel);
    private final JTextField searchField = new JTextField(18);
    private final JTextArea reportArea = new JTextArea();
    private final JComboBox<String> categoryFilter = new JComboBox<String>(new String[] {
        "All", "Food", "Transportation", "Education", "Bills", "Shopping",
        "Healthcare", "Entertainment", "Salary", "Allowance", "Business",
        "Freelance", "Gift", "Investment Return", "Other"
    });
    private final JComboBox<String> reportMonth = new JComboBox<String>();

    private DefaultTableModel createTableModel(Object[] columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public FinanceGUI() {
        setTitle("System 14 - Personal Finance and Expense Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 520);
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

    private JLabel makeGuide(String text) {
        JLabel guide = new JLabel("<html>" + text + "</html>");
        guide.setBounds(20, 10, 700, 35);
        return guide;
    }

    private JPanel createDashboard() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel heading = new JLabel("Personal Finance Dashboard");
        panel.add(heading, BorderLayout.NORTH);

        JPanel totals = new JPanel(new GridLayout(3, 2, 8, 8));
        totals.add(new JLabel("Current Month Balance:"));
        totals.add(balanceLabel);
        totals.add(new JLabel("Monthly Income:"));
        totals.add(incomeLabel);
        totals.add(new JLabel("Monthly Expenses:"));
        totals.add(expenseLabel);
        panel.add(totals, BorderLayout.CENTER);

        JTextArea guide = new JTextArea(
                "Income: Record money you receive.\n"
                + "Expenses: Record money you spend.\n"
                + "Transactions: View and manage your records.\n"
                + "Budgets: Set limits for expense categories.\n"
                + "Reports: View your finance totals.");
        guide.setEditable(false);
        guide.setLineWrap(true);
        guide.setWrapStyleWord(true);
        panel.add(guide, BorderLayout.SOUTH);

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
        addRecordButtons(panel, "Add " + type,
                () -> showTransactionDialog(null, type),
                () -> {
                    Transaction transaction = selectedTypeTransaction(table);
                    if (transaction != null) showTransactionDialog(transaction, type);
                },
                () -> deleteTypeTransaction(table));
        return panel;
    }

    private void addRecordButtons(JPanel panel, String addText,
            Runnable addAction, Runnable updateAction, Runnable deleteAction) {
        String[] labels = {addText, "Update Selected", "Delete Selected"};
        Runnable[] actions = {addAction, updateAction, deleteAction};
        int[] widths = {130, 160, 150};
        int x = 20;
        for (int i = 0; i < labels.length; i++) {
            JButton button = new JButton(labels[i]);
            button.setBounds(x, 370, widths[i], 30);
            Runnable action = actions[i];
            button.addActionListener(e -> action.run());
            panel.add(button);
            x += widths[i] + 10;
        }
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
        Transaction transaction = selectedTypeTransaction(table);
        if (transaction == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete record " + transaction.getId() + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.deleteTransaction(transaction.getId());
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
        addRecordButtons(panel, "Add Budget", this::showBudgetDialog,
                this::updateSelectedBudget, this::deleteSelectedBudget);
        return panel;
    }

    private JPanel createReports() {
        JPanel panel = new JPanel();
        panel.setLayout(null);
        panel.add(makeGuide("View all saved months or choose one month. Generate or export a report."));
        reportArea.setEditable(false);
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
        if (existing != null) {
            transactionType = existing.getType();
        }
        if (transactionType == null) {
            transactionType = "Expense";
        }
        String[] categoryOptions = transactionType.equals("Income")
                ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        JComboBox<String> category = new JComboBox<String>(categoryOptions);
        if (existing != null) {
            category.setSelectedItem(existing.getCategory());
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Description:"));
        form.add(description);
        String categoryLabel;
        if (transactionType.equals("Income")) {
            categoryLabel = "Income Source:";
        } else {
            categoryLabel = "Expense Category:";
        }
        form.add(new JLabel(categoryLabel));
        form.add(category);
        form.add(new JLabel("Amount in PHP:"));
        form.add(amount);
        form.add(new JLabel("Date (YYYY-MM-DD):"));
        form.add(date);
        String dialogTitle;
        if (existing == null) {
            dialogTitle = "Add Transaction";
        } else {
            dialogTitle = "Update Transaction";
        }
        int answer = JOptionPane.showConfirmDialog(this, form, dialogTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double value = Double.parseDouble(amount.getText().trim());
            LocalDate transactionDate = LocalDate.parse(date.getText().trim());
            if (transactionDate.isBefore(LocalDate.now())) {
                int confirm = JOptionPane.showConfirmDialog(this, "The date you entered is in the past (" + transactionDate + "). Do you want to continue?", "Confirm Past Date", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            if (existing == null) {
                manager.addTransaction(transactionType, description.getText(), (String) category.getSelectedItem(), value, transactionDate);
                JOptionPane.showMessageDialog(this, "Transaction added successfully.");
            } else {
                manager.updateTransaction(existing.getId(), transactionType, description.getText(), (String) category.getSelectedItem(), value, transactionDate);
                JOptionPane.showMessageDialog(this, "Transaction updated successfully.");
            }
            refreshAll();
            if ("Expense".equals(transactionType)) {
                YearMonth spentMonth = YearMonth.from(transactionDate);
                for (Budget budget : manager.getBudgets()) {
                    if (budget.getCategory().equals(category.getSelectedItem()) && budget.getMonth().equals(spentMonth.toString())) {
                        String alert = manager.getBudgetAlert(budget, spentMonth);
                        if (alert.startsWith("OVER BUDGET") || alert.startsWith("WARNING")) {
                            JOptionPane.showMessageDialog(this, alert, "Budget Alert", JOptionPane.WARNING_MESSAGE);
                        }
                    }
                }
            }
        } catch (NumberFormatException exception) {
            showError("Amount must be a valid number.");
        } catch (DateTimeParseException exception) {
            showError("Enter a real date in YYYY-MM-DD format. Past dates are allowed.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void showBudgetDialog() {
        editBudget(null, null, "Add Budget");
    }

    private void editBudget(String oldCategory, String oldMonth, String title) {
        String[] categories = {
            "Food", "Transportation", "Education", "Bills",
            "Shopping", "Healthcare", "Entertainment", "Other"
        };
        JComboBox<String> category = new JComboBox<String>(categories);
        JTextField limit = new JTextField(12);
        JTextField month = new JTextField(YearMonth.now().toString(), 12);

        if (oldCategory != null) {
            category.setSelectedItem(oldCategory);
            for (int i = 0; i < budgetModel.getRowCount(); i++) {
                if (budgetModel.getValueAt(i, 0).equals(oldCategory)
                        && budgetModel.getValueAt(i, 2).equals(oldMonth)) {
                    limit.setText(budgetModel.getValueAt(i, 1).toString());
                    month.setText(oldMonth);
                    break;
                }
            }
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Expense category:"));
        form.add(category);
        form.add(new JLabel("Monthly limit in PHP:"));
        form.add(limit);
        form.add(new JLabel("Budget month (YYYY-MM):"));
        form.add(month);

        int answer = JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        try {
            String newCategory = category.getSelectedItem().toString();
            String newMonth = month.getText().trim();
            double amount = Double.parseDouble(limit.getText().trim());

            if (oldCategory == null) {
                manager.saveBudget(newCategory, amount, newMonth);
            } else {
                manager.updateBudget(oldCategory, oldMonth, newCategory, amount, newMonth);
            }

            refreshAll();
            showBudgetAlert(newCategory, newMonth, amount);
            JOptionPane.showMessageDialog(this, oldCategory == null
                    ? "Budget saved successfully." : "Budget updated successfully.");
        } catch (NumberFormatException exception) {
            showError("Budget limit must be a valid number.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void showBudgetAlert(String category, String month, double limit) {
        double spent = manager.getCategoryExpense(category, YearMonth.parse(month));
        if (spent >= limit) {
            JOptionPane.showMessageDialog(this, "OVER BUDGET! " + category
                    + " has spent " + FinanceManager.money(spent) + " of "
                    + FinanceManager.money(limit) + ".", "Budget Alert",
                    JOptionPane.WARNING_MESSAGE);
        } else if (spent >= limit * 0.80) {
            JOptionPane.showMessageDialog(this,
                    "WARNING! You have used at least 80% of this budget.",
                    "Budget Alert", JOptionPane.WARNING_MESSAGE);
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
        int answer = JOptionPane.showConfirmDialog(this, "Delete the " + category + " budget for " + month + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.deleteBudget(category, month);
            refreshAll();
            JOptionPane.showMessageDialog(this, "Budget deleted.");
        }
    }

    private void updateReportMonths() {
        String selected = "All";
        if (reportMonth.getSelectedItem() != null) {
            selected = reportMonth.getSelectedItem().toString();
        }
        reportMonth.removeAllItems();
        reportMonth.addItem("All");
        ArrayList<String> months = new ArrayList<String>();
        for (Transaction transaction : manager.getTransactions()) {
            String value = YearMonth.from(transaction.getDate()).toString();
            if (!months.contains(value)) {
                months.add(value);
            }
        }
        for (Budget budget : manager.getBudgets()) {
            if (!months.contains(budget.getMonth())) {
                months.add(budget.getMonth());
            }
        }
        java.util.Collections.sort(months, java.util.Collections.reverseOrder());
        for (String value : months) reportMonth.addItem(value);
        if (selected.equals("All") || !months.contains(selected)) {
            reportMonth.setSelectedItem("All");
        } else {
            reportMonth.setSelectedItem(selected);
        }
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
        for (Transaction transaction : list) transactionModel.addRow(new Object[] {
            transaction.getId(), transaction.getType(), transaction.getDescription(), transaction.getCategory(), String.format("%.2f", transaction.getAmount()), transaction.getDate()
        });
    }

    private void refreshTypeTables() {
        incomeModel.setRowCount(0);
        expenseModel.setRowCount(0);
        for (Transaction transaction : manager.getTransactions()) {
            Object[] row = {
                transaction.getId(), transaction.getDescription(), transaction.getCategory(), String.format("%.2f", transaction.getAmount()), transaction.getDate()
            };
            if (transaction.getType().equals("Income")) {
                incomeModel.addRow(row);
            } else {
                expenseModel.addRow(row);
            }
        }
    }

    private void refreshBudgets() {
        budgetModel.setRowCount(0);
        for (Budget budget : manager.getBudgets()) {
            YearMonth budgetMonth = YearMonth.parse(budget.getMonth());
            double spent = manager.getCategoryExpense(budget.getCategory(), budgetMonth);
            double remaining = budget.getLimit() - spent;
            String status;
            if (remaining < 0) {
                status = "OVER BUDGET";
            } else if (spent >= budget.getLimit() * 0.80) {
                status = "WARNING";
            } else {
                status = "WITHIN BUDGET";
            }
            budgetModel.addRow(new Object[] {
                budget.getCategory(), String.format("%.2f", budget.getLimit()), budget.getMonth(), String.format("%.2f", spent), String.format("%.2f", remaining), status
            });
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
        if (reportMonth.getSelectedItem() == null) {
            return;
        }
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
        for (Transaction transaction : list) {
            boolean categoryOK = categoryFilter.getSelectedItem().equals("All") || transaction.getCategory().equals(categoryFilter.getSelectedItem());
            if (categoryOK) {
                filtered.add(transaction);
            }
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
        String category = budgetModel.getValueAt(row, 0).toString();
        String month = budgetModel.getValueAt(row, 2).toString();
        editBudget(category, month, "Update Budget");
    }

    private void exportReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Monthly_Finance_Report.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (FileWriter writer = new FileWriter(chooser.getSelectedFile())) {
                writer.write(reportArea.getText());
                JOptionPane.showMessageDialog(this, "Report exported successfully.");
            } catch (IOException exception) {
                showError("Could not save the report.");
            }
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / Operation Error", JOptionPane.ERROR_MESSAGE);
    }
}
