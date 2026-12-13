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

// This class contains the main operations and calculations.
public class FinanceManager {
    private ArrayList<Transaction> transactions = new ArrayList<>();
    private ArrayList<Budget> budgets = new ArrayList<>();
    private int nextId = 1;
    private final String dataFile = "finance_data.txt";

    public FinanceManager() {
        loadData();
    }

    // Add a new transaction.
    public void addTransaction(String type, String description, String category,
                               double amount, LocalDate date) {
        checkTransaction(type, description, category, amount, date);

        Transaction newTransaction = new Transaction(
                nextId, type, description, category, amount, date);
        transactions.add(newTransaction);
        nextId++;
        saveData();
    }

    // Find a transaction by its ID.
    public Transaction findTransaction(int id) {
        for (Transaction t : transactions) {
            if (t.getId() == id) {
                return t;
            }
        }
        return null;
    }

    // Update an existing transaction.
    public void updateTransaction(int id, String type, String description,
                                  String category, double amount, LocalDate date) {
        checkTransaction(type, description, category, amount, date);

        Transaction t = findTransaction(id);
        if (t == null) {
            throw new IllegalArgumentException("Transaction was not found.");
        }

        t.setType(type);
        t.setDescription(description);
        t.setCategory(category);
        t.setAmount(amount);
        t.setDate(date);
        saveData();
    }

    // Delete a transaction.
    public void deleteTransaction(int id) {
        Transaction t = findTransaction(id);

        if (t == null) {
            throw new IllegalArgumentException("Transaction was not found.");
        }

        transactions.remove(t);
        saveData();
    }


    // Return a copy of all transactions.
    public ArrayList<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }

    // Search by ID, type, description, or category.
    public ArrayList<Transaction> searchTransactions(String word) {
        ArrayList<Transaction> result = new ArrayList<>();
        String search = word.toLowerCase().trim();

        for (Transaction t : transactions) {
            if (String.valueOf(t.getId()).contains(search)
                    || t.getType().toLowerCase().contains(search)
                    || t.getDescription().toLowerCase().contains(search)
                    || t.getCategory().toLowerCase().contains(search)) {
                result.add(t);
            }
        }
        return result;
    }

    // Check that the transaction information is valid.
    private void checkTransaction(String type, String description, String category,
                                  double amount, LocalDate date) {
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
            throw new IllegalArgumentException("Date cannot be in the future.");
        }
    }

    // Check that an income uses an income source.
    private boolean isIncomeCategory(String category) {
        return category.equals("Salary") || category.equals("Allowance")
                || category.equals("Business") || category.equals("Freelance")
                || category.equals("Gift") || category.equals("Investment Return")
                || category.equals("Other");
    }

    // Check that an expense uses an expense category.
    private boolean isExpenseCategory(String category) {
        return category.equals("Food") || category.equals("Transportation")
                || category.equals("Education") || category.equals("Bills")
                || category.equals("Shopping") || category.equals("Healthcare")
                || category.equals("Entertainment") || category.equals("Other");
    }

    // Add a budget, or change the limit if that category already has one.
    public void saveBudget(String category, double limit) {
        saveBudget(category, limit, YearMonth.now().toString());
    }

    public void saveBudget(String category, double limit, String month) {
        if (!isExpenseCategory(category)) {
            throw new IllegalArgumentException("Choose an expense category for a budget.");
        }
        if (limit <= 0 || Double.isNaN(limit) || Double.isInfinite(limit)) {
            throw new IllegalArgumentException("Budget must be greater than zero.");
        }
        try {
            YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Month must use YYYY-MM format.");
        }
        for (Budget b : budgets) {
            if (b.getCategory().equals(category) && b.getMonth().equals(month)) {
                b.setLimit(limit);
                saveData();
                return;
            }
        }
        budgets.add(new Budget(category, limit, month));
        saveData();
    }


    // Update a budget without deleting it if the new information is invalid.
    public void updateBudget(String oldCategory, String oldMonth, String newCategory,
                             double newLimit, String newMonth) {
        if (!isExpenseCategory(newCategory)) {
            throw new IllegalArgumentException("Choose an expense category for a budget.");
        }
        if (newLimit <= 0 || Double.isNaN(newLimit) || Double.isInfinite(newLimit)) {
            throw new IllegalArgumentException("Budget must be greater than zero.");
        }
        try {
            YearMonth.parse(newMonth);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Month must use YYYY-MM format.");
        }
        for (Budget b : budgets) {
            if (b.getCategory().equals(newCategory) && b.getMonth().equals(newMonth)
                    && !(b.getCategory().equals(oldCategory) && b.getMonth().equals(oldMonth))) {
                throw new IllegalArgumentException("A budget already exists for this category and month.");
            }
        }
        for (Budget b : budgets) {
            if (b.getCategory().equals(oldCategory) && b.getMonth().equals(oldMonth)) {
                b.setCategory(newCategory);
                b.setLimit(newLimit);
                b.setMonth(newMonth);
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
        for (int i = 0; i < budgets.size(); i++) {
            if (budgets.get(i).getCategory().equals(category)
                    && budgets.get(i).getMonth().equals(month)) {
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

    // Calculate the total income or expense for the selected month.
    public double getTotal(String type, YearMonth month) {
        double total = 0;

        for (Transaction t : transactions) {
            if (t.getType().equals(type)
                    && YearMonth.from(t.getDate()).equals(month)) {
                total += t.getAmount();
            }
        }
        return total;
    }

    // Calculate expenses for one category in the selected month.
    public double getCategoryExpense(String category, YearMonth month) {
        double total = 0;

        for (Transaction t : transactions) {
            if (t.getType().equals("Expense")
                    && t.getCategory().equals(category)
                    && YearMonth.from(t.getDate()).equals(month)) {
                total += t.getAmount();
            }
        }
        return total;
    }

    // Show a warning when 80% of the budget is used.
    public String getBudgetAlert(Budget budget, YearMonth month) {
        if (!budget.getMonth().equals(month.toString())) return "NOT THIS MONTH";
        double spent = getCategoryExpense(budget.getCategory(), month);

        if (spent >= budget.getLimit()) {
            return "OVER BUDGET: " + budget.getCategory() + " spent "
                    + money(spent) + " / " + money(budget.getLimit());
        } else if (spent >= budget.getLimit() * 0.80) {
            return "WARNING: " + budget.getCategory()
                    + " has used at least 80% of its budget.";
        } else {
            return "OK: " + budget.getCategory() + " is within budget.";
        }
    }


    // Save transactions and budgets so they are still available next time.
    private void saveData() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dataFile))) {
            writer.write("NEXT|" + nextId);
            writer.newLine();
            for (Transaction t : transactions) {
                writer.write("T|" + t.getId() + "|" + clean(t.getType()) + "|"
                        + clean(t.getDescription()) + "|" + clean(t.getCategory()) + "|"
                        + t.getAmount() + "|" + t.getDate());
                writer.newLine();
            }
            for (Budget b : budgets) {
                writer.write("B|" + clean(b.getCategory()) + "|" + b.getLimit() + "|" + b.getMonth());
                writer.newLine();
            }
        } catch (IOException ex) {
            System.out.println("Could not save finance records: " + ex.getMessage());
        }
    }

    // Load saved records when the program starts.
    private void loadData() {
        File file = new File(dataFile);
        if (!file.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|", -1);
                if (parts[0].equals("NEXT") && parts.length == 2) {
                    nextId = Integer.parseInt(parts[1]);
                } else if (parts[0].equals("T") && parts.length == 7) {
                    transactions.add(new Transaction(Integer.parseInt(parts[1]), parts[2],
                            parts[3], parts[4], Double.parseDouble(parts[5]), LocalDate.parse(parts[6])));
                } else if (parts[0].equals("B") && parts.length == 4) {
                    budgets.add(new Budget(parts[1], Double.parseDouble(parts[2]), parts[3]));
                }
            }
        } catch (IOException | NumberFormatException | DateTimeParseException ex) {
            transactions.clear();
            budgets.clear();
            nextId = 1;
            System.out.println("Could not load saved finance records: " + ex.getMessage());
        }
    }

    private String clean(String value) {
        return value.replace("|", " ").replace("\n", " ").replace("\r", " ");
    }

    public static String money(double amount) {
        return String.format("PHP %,.2f", amount);
    }
}
