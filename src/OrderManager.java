import java.util.ArrayList;
import java.util.PriorityQueue;

/**
 * Keeps every order in an ArrayList (history, read in order for receipts and analytics)
 * and the orders still being worked on in a PriorityQueue ordered by Order.compareTo.
 */
public class OrderManager {
    private PriorityQueue<Order> activeQueue = new PriorityQueue<Order>();
    private ArrayList<Order> allOrders = new ArrayList<Order>();
    private int nextId = 1001;

    public OrderManager() {
        load();
    }

    public void load() {
        activeQueue.clear();
        allOrders.clear();
        for (String line : FileHelper.readLines("orders.txt")) {
            try {
                Order order = Order.fromFileLine(line);
                allOrders.add(order);
                if (!order.getStatus().equals("COMPLETED")) {
                    activeQueue.add(order);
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
        activeQueue.add(order);
        FileHelper.appendLine("orders.txt", order.toFileLine());
    }

    /** Active orders from most to least important. Polls a copy so the real queue is untouched. */
    public ArrayList<Order> getQueueInOrder() {
        PriorityQueue<Order> copy = new PriorityQueue<Order>(activeQueue);
        ArrayList<Order> sorted = new ArrayList<Order>();
        while (!copy.isEmpty()) {
            sorted.add(copy.poll());
        }
        return sorted;
    }

    public Order peekNext() {
        return activeQueue.peek();
    }

    public void markReady(Order order) {
        order.setStatus("READY");
        save();
    }

    /** Takes a finished order out of the queue. It stays in orders.txt for history and analytics. */
    public void complete(Order order) {
        activeQueue.remove(order);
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

    public int getActiveCount() {
        return activeQueue.size();
    }

    public void save() {
        ArrayList<String> lines = new ArrayList<String>();
        for (Order order : allOrders) {
            lines.add(order.toFileLine());
        }
        FileHelper.writeLines("orders.txt", lines);
    }
}
