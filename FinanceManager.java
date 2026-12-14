import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class FinanceManager {
    private ArrayList<Transaction> transactions = new ArrayList<>();
    private ArrayList<Budget> budgets = new ArrayList<>();
    private int nextId = 1;
    private final String dataFile = "finance_data.txt";

    public FinanceManager() {
        loadData();
    }

    public void addTransaction(String type, String description, String category, double amount, LocalDate date) {
        checkTransaction(type, description, category, amount, date);
        Transaction newTransaction = new Transaction(nextId, type, description, category, amount, date);
        transactions.add(newTransaction);
        nextId++;
        saveData();
    }

    public Transaction findTransaction(int id) {
        for (Transaction transaction : transactions) {
            if (transaction.getId() == id) {
                return transaction;
            }
        }
        return null;
    }

    public void updateTransaction(int id, String type, String description, String category, double amount, LocalDate date) {
        checkTransaction(type, description, category, amount, date);
        Transaction transaction = findTransaction(id);
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction was not found.");
        }
        transaction.setType(type);
        transaction.setDescription(description);
        transaction.setCategory(category);
        transaction.setAmount(amount);
        transaction.setDate(date);
        saveData();
    }

    public void deleteTransaction(int id) {
        Transaction transaction = findTransaction(id);
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction was not found.");
        }
        transactions.remove(transaction);
        saveData();
    }

    public ArrayList<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    public ArrayList<Transaction> searchTransactions(String word) {
        ArrayList<Transaction> result = new ArrayList<>();
        String search = word.toLowerCase().trim();
        for (Transaction transaction : transactions) {
            if (String.valueOf(transaction.getId()).contains(search) || transaction.getType().toLowerCase().contains(search) || transaction.getDescription().toLowerCase().contains(search) || transaction.getCategory().toLowerCase().contains(search)) {
                result.add(transaction);
            }
        }
        return result;
    }

    private void checkTransaction(String type, String description, String category, double amount, LocalDate date) {
        if (!type.equals("Income") && !type.equals("Expense")) {
            throw new IllegalArgumentException("Choose Income or Expense.");
        }
        if (description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }
        if (category.trim().isEmpty()) {
            throw new IllegalArgumentException("Choose a category.");
        }
        if (type.equals("Income") && !isIncomeCategory(category)) {
            throw new IllegalArgumentException("Choose a valid income source, such as Salary, Allowance, Business, or Gift.");
        }
        if (type.equals("Expense") && !isExpenseCategory(category)) {
            throw new IllegalArgumentException("Choose a valid expense category, such as Food, Transportation, Education, or Bills.");
        }
        if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Enter a valid date.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Future dates are not allowed. You can enter today or an earlier date.");
        }
    }

    private boolean isIncomeCategory(String category) {
        return category.equals("Salary") || category.equals("Allowance") || category.equals("Business") || category.equals("Freelance") || category.equals("Gift") || category.equals("Investment Return") || category.equals("Other");
    }

    private boolean isExpenseCategory(String category) {
        return category.equals("Food") || category.equals("Transportation") || category.equals("Education") || category.equals("Bills") || category.equals("Shopping") || category.equals("Healthcare") || category.equals("Entertainment") || category.equals("Other");
    }

    private void checkBudget(String category, double limit, String month) {
        if (!isExpenseCategory(category)) {
            throw new IllegalArgumentException("Choose an expense category for a budget.");
        }
        if (limit <= 0 || Double.isNaN(limit) || Double.isInfinite(limit)) {
            throw new IllegalArgumentException("Budget must be greater than zero.");
        }
        try {
            YearMonth.parse(month);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Month must use YYYY-MM format.");
        }
    }

    public void saveBudget(String category, double limit) {
        saveBudget(category, limit, YearMonth.now().toString());
    }

    public void saveBudget(String category, double limit, String month) {
        checkBudget(category, limit, month);
        for (Budget budget : budgets) {
            if (budget.getCategory().equals(category) && budget.getMonth().equals(month)) {
                budget.setLimit(limit);
                saveData();
                return;
            }
        }
        budgets.add(new Budget(category, limit, month));
        saveData();
    }

    public void updateBudget(String oldCategory, String oldMonth, String newCategory, double newLimit, String newMonth) {
        checkBudget(newCategory, newLimit, newMonth);
        for (Budget budget : budgets) {
            if (budget.getCategory().equals(newCategory) && budget.getMonth().equals(newMonth) && !(budget.getCategory().equals(oldCategory) && budget.getMonth().equals(oldMonth))) {
                throw new IllegalArgumentException("A budget already exists for this category and month.");
            }
        }
        for (Budget budget : budgets) {
            if (budget.getCategory().equals(oldCategory) && budget.getMonth().equals(oldMonth)) {
                budget.setCategory(newCategory);
                budget.setLimit(newLimit);
                budget.setMonth(newMonth);
                saveData();
                return;
            }
        }
        throw new IllegalArgumentException("Budget was not found.");
    }

    public void deleteBudget(String category) {
        deleteBudget(category, YearMonth.now().toString());
    }

    public void deleteBudget(String category, String month) {
        for (int i = 0; i<budgets.size(); i++) {
            if (budgets.get(i).getCategory().equals(category) && budgets.get(i).getMonth().equals(month)) {
                budgets.remove(i);
                saveData();
                return;
            }
        }
        throw new IllegalArgumentException("Budget was not found.");
    }

    public ArrayList<Budget> getBudgets() {
        return new ArrayList<>(budgets);
    }

    public double getTotal(String type, YearMonth month) {
        double total = 0;
        for (Transaction transaction : transactions) {
            if (transaction.getType().equals(type) && YearMonth.from(transaction.getDate()).equals(month)) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public double getCategoryExpense(String category, YearMonth month) {
        double total = 0;
        for (Transaction transaction : transactions) {
            if (transaction.getType().equals("Expense") && transaction.getCategory().equals(category) && YearMonth.from(transaction.getDate()).equals(month)) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public String getBudgetAlert(Budget budget, YearMonth month) {
        if (!budget.getMonth().equals(month.toString())) {
            return "NOT THIS MONTH";
        }
        double spent = getCategoryExpense(budget.getCategory(), month);
        if (spent>= budget.getLimit()) {
            return "OVER BUDGET: " + budget.getCategory() + " spent " + money(spent) + " / " + money(budget.getLimit());
        } else if (spent>= budget.getLimit() * 0.80) {
            return "WARNING: " + budget.getCategory() + " has used at least 80% of its budget.";
        } else {
            return "OK: " + budget.getCategory() + " is within budget.";
        }
    }

    private void saveData() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dataFile))) {
            writer.write("NEXT|" + nextId);
            writer.newLine();
            for (Transaction transaction : transactions) {
                writer.write("T|" + transaction.getId() + "|" + clean(transaction.getType()) + "|" + clean(transaction.getDescription()) + "|" + clean(transaction.getCategory()) + "|" + transaction.getAmount() + "|" + transaction.getDate());
                writer.newLine();
            }
            for (Budget budget : budgets) {
                writer.write("B|" + clean(budget.getCategory()) + "|" + budget.getLimit() + "|" + budget.getMonth());
                writer.newLine();
            }
        } catch (IOException exception) {
            System.out.println("Could not save finance records: " + exception.getMessage());
        }
    }

    private void loadData() {
        File file = new File(dataFile);
        if (!file.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|", - 1);
                if (parts[ 0].equals("NEXT") && parts.length == 2) {
                    nextId = Integer.parseInt(parts[ 1]);
                } else if (parts[ 0].equals("T") && parts.length == 7) {
                    transactions.add(new Transaction(Integer.parseInt(parts[ 1]), parts[ 2], parts[ 3], parts[ 4], Double.parseDouble(parts[ 5]), LocalDate.parse(parts[ 6])));
                } else if (parts[ 0].equals("B") && parts.length == 4) {
                    budgets.add(new Budget(parts[ 1], Double.parseDouble(parts[ 2]), parts[ 3]));
                }
            }
        } catch (IOException | NumberFormatException | DateTimeParseException exception) {
            transactions.clear();
            budgets.clear();
            nextId = 1;
            System.out.println("Could not load saved finance records: " + exception.getMessage());
        }
    }

    private String clean(String value) {
        return value.replace("|", " ").replace("\n", " ").replace("\r", " ");
    }

    public static String money(double amount) {
        return String.format("PHP %,.2f", amount);
    }
}
