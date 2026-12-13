import java.time.YearMonth;
import java.time.LocalDate;
import java.util.ArrayList;

// This class prepares simple finance reports.
public class ReportGenerator {
    private FinanceManager manager;

    public ReportGenerator(FinanceManager manager) {
        this.manager = manager;
    }

    // Create a report for one month, or all recorded months when month is null.
    public String createMonthlyReport(YearMonth month) {
        boolean allMonths = (month == null);
        double income = 0;
        double expenses = 0;
        ArrayList<Transaction> transactions = manager.getTransactions();

        for (Transaction t : transactions) {
            if (allMonths || YearMonth.from(t.getDate()).equals(month)) {
                if (t.getType().equals("Income")) income += t.getAmount();
                else expenses += t.getAmount();
            }
        }

        String report = "PERSONAL FINANCE AND EXPENSE MANAGEMENT REPORT\n";
        String periodName;
        if (allMonths) {
            periodName = "ALL RECORDED MONTHS";
        } else {
            periodName = month.toString();
        }
        report += "Report Period: " + periodName + "\n";
        report += "Generated On: " + LocalDate.now() + "\n";
        report += "--------------------------------------------------\n";
        report += "FINANCIAL SUMMARY\n";
        report += "Total Income:       " + FinanceManager.money(income) + "\n";
        report += "Total Expenses:     " + FinanceManager.money(expenses) + "\n";
        report += "Remaining Balance:  " + FinanceManager.money(income - expenses) + "\n\n";

        ArrayList<String> incomeCategories = new ArrayList<String>();
        ArrayList<String> expenseCategories = new ArrayList<String>();
        for (Transaction t : transactions) {
            if (!allMonths && !YearMonth.from(t.getDate()).equals(month)) continue;
            ArrayList<String> target;
            if (t.getType().equals("Income")) {
                target = incomeCategories;
            } else {
                target = expenseCategories;
            }

            if (!target.contains(t.getCategory())) {
                target.add(t.getCategory());
            }
        }

        report += "INCOME BY CATEGORY\n";
        if (incomeCategories.isEmpty()) report += "No income records found.\n";
        for (String category : incomeCategories) {
            report += category + ": " + FinanceManager.money(categoryTotal(transactions, "Income", category, month, allMonths)) + "\n";
        }

        report += "\nEXPENSES BY CATEGORY\n";
        if (expenseCategories.isEmpty()) report += "No expense records found.\n";
        String highestCategory = "";
        double highestAmount = 0;
        for (String category : expenseCategories) {
            double total = categoryTotal(transactions, "Expense", category, month, allMonths);
            report += category + ": " + FinanceManager.money(total) + "\n";
            if (total > highestAmount) {
                highestAmount = total;
                highestCategory = category;
            }
        }
        if (!highestCategory.isEmpty()) report += "Highest spending category: " + highestCategory + " (" + FinanceManager.money(highestAmount) + ")\n";

        report += "\nBUDGET STATUS\n";
        boolean foundBudget = false;
        for (Budget b : manager.getBudgets()) {
            if (allMonths || b.getMonth().equals(month.toString())) {
                foundBudget = true;
                double spent = 0;
                for (Transaction t : transactions) {
                    if (t.getType().equals("Expense") && t.getCategory().equals(b.getCategory())
                            && YearMonth.from(t.getDate()).toString().equals(b.getMonth())) spent += t.getAmount();
                }
                double remaining = b.getLimit() - spent;
                String status;
                if (remaining < 0) {
                    status = "OVER BUDGET";
                } else if (spent >= b.getLimit() * 0.80) {
                    status = "WARNING";
                } else {
                    status = "WITHIN BUDGET";
                }
                report += b.getCategory() + " (" + b.getMonth() + "): Limit " + FinanceManager.money(b.getLimit())
                        + " | Spent " + FinanceManager.money(spent) + " | Remaining " + FinanceManager.money(remaining)
                        + " | " + status + "\n";
            }
        }
        if (!foundBudget) report += "No budgets have been set for this period.\n";

        report += "\nFINANCIAL READING\n";
        if (income == 0 && expenses == 0) report += "No transactions are recorded for this period.\n";
        else {
            if (income > expenses) {
                report += "Your income is higher than your expenses.\n";
            } else if (expenses > income) {
                report += "Your expenses are higher than your income. Review your spending.\n";
            } else {
                report += "Your income and expenses are equal.\n";
            }

            if (income > 0) {
                report += "You spent " + String.format("%.1f%%", expenses / income * 100)
                        + " of your recorded income.\n";
            } else if (expenses > 0) {
                report += "Expenses were recorded, but no income was recorded.\n";
            }
        }
        report += "\nNote: The report uses all saved transactions and budgets for the selected period.\n";
        return report;
    }

    private double categoryTotal(ArrayList<Transaction> transactions, String type, String category,
                                 YearMonth month, boolean allMonths) {
        double total = 0;
        for (Transaction t : transactions) {
            if (t.getType().equals(type) && t.getCategory().equals(category)
                    && (allMonths || YearMonth.from(t.getDate()).equals(month))) total += t.getAmount();
        }
        return total;
    }
}
