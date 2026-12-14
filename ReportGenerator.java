import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;

public class ReportGenerator {
    private FinanceManager manager;

    public ReportGenerator(FinanceManager manager) {
        this.manager = manager;
    }

    public String createMonthlyReport(YearMonth month) {
        ArrayList<Transaction> transactions = manager.getTransactions();
        double totalIncome = 0;
        double totalExpenses = 0;
        String period;
        if (month == null) {
            period = "ALL RECORDED MONTHS";
        } else {
            period = month.toString();
        }
        for (Transaction transaction : transactions) {
            boolean sameMonth = month == null || YearMonth.from(transaction.getDate()).equals(month);
            if (sameMonth) {
                if (transaction.getType().equals("Income")) {
                    totalIncome += transaction.getAmount();
                } else {
                    totalExpenses += transaction.getAmount();
                }
            }
        }
        String report = "PERSONAL FINANCE REPORT\n";
        report += "Report Period: " + period + "\n";
        report += "Generated On: " + LocalDate.now() + "\n";
        report += "----------------------------------------\n";
        report += "FINANCIAL SUMMARY\n";
        report += "Total Income: " + FinanceManager.money(totalIncome) + "\n";
        report += "Total Expenses: " + FinanceManager.money(totalExpenses) + "\n";
        report += "Balance: " + FinanceManager.money(totalIncome - totalExpenses) + "\n\n";
        report += "INCOME BY CATEGORY\n";
        ArrayList<String> incomeCategories = new ArrayList<String>();
        for (Transaction transaction : transactions) {
            boolean sameMonth = month == null || YearMonth.from(transaction.getDate()).equals(month);
            if (sameMonth && transaction.getType().equals("Income") && !incomeCategories.contains(transaction.getCategory())) {
                incomeCategories.add(transaction.getCategory());
            }
        }
        if (incomeCategories.isEmpty()) {
            report += "No income records.\n";
        }
        for (String category : incomeCategories) {
            double total = getCategoryTotal(transactions, "Income", category, month);
            report += category + ": " + FinanceManager.money(total) + "\n";
        }
        report += "\nEXPENSES BY CATEGORY\n";
        ArrayList<String> expenseCategories = new ArrayList<String>();
        String highestCategory = "";
        double highestAmount = 0;
        for (Transaction transaction : transactions) {
            boolean sameMonth = month == null || YearMonth.from(transaction.getDate()).equals(month);
            if (sameMonth && transaction.getType().equals("Expense") && !expenseCategories.contains(transaction.getCategory())) {
                expenseCategories.add(transaction.getCategory());
            }
        }
        if (expenseCategories.isEmpty()) {
            report += "No expense records.\n";
        }
        for (String category : expenseCategories) {
            double total = getCategoryTotal(transactions, "Expense", category, month);
            report += category + ": " + FinanceManager.money(total) + "\n";
            if (total> highestAmount) {
                highestAmount = total;
                highestCategory = category;
            }
        }
        if (!highestCategory.equals("")) {
            report += "Highest Spending: " + highestCategory + "\n";
        }
        report += "\nBUDGET STATUS\n";
        boolean hasBudget = false;
        for (Budget budget : manager.getBudgets()) {
            boolean sameMonth = month == null || budget.getMonth().equals(month.toString());
            if (sameMonth) {
                hasBudget = true;
                YearMonth budgetMonth = YearMonth.parse(budget.getMonth());
                double spent = manager.getCategoryExpense(budget.getCategory(), budgetMonth);
                double remaining = budget.getLimit() - spent;
                String status;
                if (spent> budget.getLimit()) {
                    status = "OVER BUDGET";
                } else if (spent>= budget.getLimit() * 0.80) {
                    status = "WARNING";
                } else {
                    status = "WITHIN BUDGET";
                }
                report += budget.getCategory() + " (" + budget.getMonth() + ")";
                report += " - Limit: " + FinanceManager.money(budget.getLimit());
                report += " - Spent: " + FinanceManager.money(spent);
                report += " - Remaining: " + FinanceManager.money(remaining);
                report += " - " + status + "\n";
            }
        }
        if (!hasBudget) {
            report += "No budgets found.\n";
        }
        return report;
    }

    private double getCategoryTotal(ArrayList<Transaction> transactions, String type, String category, YearMonth month) {
        double total = 0;
        for (Transaction transaction : transactions) {
            boolean sameMonth = month == null || YearMonth.from(transaction.getDate()).equals(month);
            if (sameMonth && transaction.getType().equals(type) && transaction.getCategory().equals(category)) {
                total += transaction.getAmount();
            }
        }
        return total;
    }
}
