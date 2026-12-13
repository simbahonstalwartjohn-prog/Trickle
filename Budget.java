// This class stores one budget for one expense category and month.
public class Budget {
    private String category;
    private double limit;
    private String month;

    public Budget(String category, double limit) {
        this(category, limit, java.time.YearMonth.now().toString());
    }

    public Budget(String category, double limit, String month) {
        this.category = category;
        this.limit = limit;
        this.month = month;
    }

    public String getCategory() {
        return category;
    }

    public double getLimit() {
        return limit;
    }

    public String getMonth() {
        return month;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setLimit(double limit) {
        this.limit = limit;
    }

    public void setMonth(String month) {
        this.month = month;
    }
}
