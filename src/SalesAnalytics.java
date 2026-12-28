import java.util.ArrayList;
import java.util.HashMap;

/**
 * Reads Data/orders.txt and works out the numbers shown on the business dashboard,
 * counting only the orders of the location the staff member works at.
 * Recalculated on start-up and every time an order is placed.
 */
public class SalesAnalytics {
    private double totalRevenue;
    private double totalSales;
    private int orderCount;
    private String storeNumber = "";             // the location being counted; nothing is counted until one is set
    private int pickupCount;
    private int deliveryCount;
    private double tipTotal;
    private HashMap<String, Integer> unitsByItem = new HashMap<String, Integer>();
    private HashMap<String, Integer> flavorCounts = new HashMap<String, Integer>();
    private HashMap<String, Integer> toppingCounts = new HashMap<String, Integer>();

    public SalesAnalytics() {
        recalculate();
    }

    /** Counts only this location's orders from now on (null counts nothing), then recalculates. */
    public void setStore(Store store) {
        storeNumber = store == null ? "" : store.getNumber();
        recalculate();
    }

    public void recalculate() {
        totalRevenue = 0;
        totalSales = 0;
        tipTotal = 0;
        orderCount = 0;
        pickupCount = 0;
        deliveryCount = 0;
        unitsByItem.clear();
        flavorCounts.clear();
        toppingCounts.clear();

        for (String line : FileHelper.readLines("orders.txt")) {
            Order order;
            try {
                order = Order.fromFileLine(line);
            } catch (RuntimeException e) {
                continue;
            }
            if (storeNumber.length() == 0 || !order.getStoreNumber().equals(storeNumber)) continue;
            orderCount++;
            totalRevenue += order.getTotal();
            totalSales += order.getSubtotal() - order.getDiscount();
            tipTotal += order.getTip();
            if (order.getFulfillment().getType().equals("DELIVERY")) {
                deliveryCount++;
            } else {
                pickupCount++;
            }
            for (CartItem item : order.getItems()) {
                addCount(unitsByItem, item.getItemName(), item.getQuantity());
                for (String flavor : item.getFlavors()) {
                    addCount(flavorCounts, flavor, item.getQuantity());
                }
                // a drink can have several toppings ("Tapioca boba, Lychee jelly"), so count each one
                if (item.getTopping().length() > 0 && !item.getTopping().equals("No topping")) {
                    for (String topping : item.getTopping().split(", ")) {
                        addCount(toppingCounts, topping, item.getQuantity());
                    }
                }
            }
        }
    }

    private void addCount(HashMap<String, Integer> map, String key, int amount) {
        if (map.containsKey(key)) {
            map.put(key, map.get(key) + amount);
        } else {
            map.put(key, amount);
        }
    }

    /** Keys of a count map, largest count first (insertion sort, the lists are short). */
    public static ArrayList<String> ranked(HashMap<String, Integer> map, int limit) {
        ArrayList<String> keys = new ArrayList<String>(map.keySet());
        for (int i = 1; i < keys.size(); i++) {
            String key = keys.get(i);
            int j = i - 1;
            while (j >= 0 && map.get(keys.get(j)) < map.get(key)) {
                keys.set(j + 1, keys.get(j));
                j--;
            }
            keys.set(j + 1, key);
        }
        while (keys.size() > limit) {
            keys.remove(keys.size() - 1);
        }
        return keys;
    }

    public double getAverageOrder() {
        return orderCount == 0 ? 0 : totalRevenue / orderCount;
    }

    public double getTotalRevenue() { return totalRevenue; }
    public double getTotalSales() { return totalSales; }
    public double getTipTotal() { return tipTotal; }
    public int getOrderCount() { return orderCount; }
    public int getPickupCount() { return pickupCount; }
    public int getDeliveryCount() { return deliveryCount; }
    public HashMap<String, Integer> getUnitsByItem() { return unitsByItem; }
    public HashMap<String, Integer> getFlavorCounts() { return flavorCounts; }
    public HashMap<String, Integer> getToppingCounts() { return toppingCounts; }
}
