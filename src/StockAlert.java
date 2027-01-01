/**
 * One menu item that is running low. It implements Comparable so a PriorityQueue
 * hands out the emptiest item first (fewest left, then alphabetical).
 */
public class StockAlert implements Comparable<StockAlert> {
    private MenuItem item;
    private int stock;   // the count when the alert was made, so sorting can't change under the queue

    public StockAlert(MenuItem item) {
        this.item = item;
        this.stock = item.getStock();
    }

    public MenuItem getItem() { return item; }
    public int getStock() { return stock; }

    @Override
    public int compareTo(StockAlert other) {
        int result = Integer.compare(stock, other.stock);
        if (result == 0) result = item.getName().compareTo(other.item.getName());
        return result;
    }
}
