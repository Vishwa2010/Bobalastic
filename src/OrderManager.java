import java.util.ArrayList;

/**
 * Keeps every order in an ArrayList (history, read in order for receipts and analytics)
 * and the orders still being worked on in a RedBlackTree ordered by Order.compareTo.
 * The tree keeps the open orders sorted at all times, finds the next order to make in
 * O(log n), and can take any one order out in O(log n) when it is completed.
 */
public class OrderManager {
    private RedBlackTree<Order> activeOrders = new RedBlackTree<Order>();
    private ArrayList<Order> allOrders = new ArrayList<Order>();
    private int nextId = 1001;

    public OrderManager() {
        load();
    }

    public void load() {
        activeOrders.clear();
        allOrders.clear();
        for (String line : FileHelper.readLines("orders.txt")) {
            try {
                Order order = Order.fromFileLine(line);
                allOrders.add(order);
                if (!order.getStatus().equals("COMPLETED")) {
                    activeOrders.insert(order);
                }
                nextId = Math.max(nextId, order.getId() + 1);
            } catch (RuntimeException e) {
                System.out.println("Skipped an order line that could not be read.");
            }
        }
    }

    public int takeNextId() {
        return nextId++;
    }

    public void placeOrder(Order order) {
        allOrders.add(order);
        activeOrders.insert(order);
        FileHelper.appendLine("orders.txt", order.toFileLine());
    }

    /**
     * One location's active orders from most to least important. The tree is already sorted, so this
     * just walks it from the smallest key up (nothing is copied or taken out).
     * With no store (nobody signed in) there is nothing to show, and orders from older versions that
     * don't say which store they were for are never shown.
     */
    public ArrayList<Order> getQueueInOrder(Store store) {
        ArrayList<Order> sorted = new ArrayList<Order>();
        for (Order order : activeOrders) {
            if (isFrom(order, store)) sorted.add(order);
        }
        return sorted;
    }

    private static boolean isFrom(Order order, Store store) {
        return store != null && order.getStoreNumber().equals(store.getNumber());
    }

    public Order peekNext() {
        return activeOrders.first();
    }

    public void markReady(Order order) {
        order.setStatus("READY");
        save();
    }

    /** Takes a finished order out of the queue. It stays in orders.txt for history and analytics. */
    public void complete(Order order) {
        activeOrders.remove(order);   // O(log n); the order's key doesn't change, so the tree can find it
        order.setStatus("COMPLETED");
        save();
    }

    public ArrayList<Order> getOrdersFor(String username) {
        ArrayList<Order> result = new ArrayList<Order>();
        for (int i = allOrders.size() - 1; i >= 0; i--) {
            if (allOrders.get(i).getUsername().equals(username)) {
                result.add(allOrders.get(i));
            }
        }
        return result;
    }

    /** How many of one location's orders are still open. */
    public int getActiveCount(Store store) {
        int count = 0;
        for (Order order : activeOrders) {
            if (isFrom(order, store)) count++;
        }
        return count;
    }

    public void save() {
        ArrayList<String> lines = new ArrayList<String>();
        for (Order order : allOrders) {
            lines.add(order.toFileLine());
        }
        FileHelper.writeLines("orders.txt", lines);
    }
}
