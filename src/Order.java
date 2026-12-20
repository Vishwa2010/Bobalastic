import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

/**
 * A placed order. Orders sit in a PriorityQueue on the business side, so this class
 * implements Comparable with a compareTo that weighs time placed, total price and item count.
 */
public class Order implements Comparable<Order> {
    public static final double TAX_RATE = 0.0825;  // Texas state + local sales tax

    private int id;
    private String username;
    private long timePlaced;
    private String status;   // ACTIVE, READY or COMPLETED
    private Fulfillment fulfillment;
    private ArrayList<CartItem> items;
    private double subtotal;
    private double discount;
    private String rewardUsed;
    private double tax;
    private double tip;
    private double total;
    private String phone = "";
    private String storeNumber = "";
    private String details = "";   // when, how they pay, and any note

    /** New order from checkout. Tax is worked out here from the subtotal, discount and delivery fee. */
    public Order(int id, String username, ArrayList<CartItem> items, Fulfillment fulfillment,
                 double discount, String rewardUsed, double tip) {
        this.id = id;
        this.username = username;
        this.items = items;
        this.fulfillment = fulfillment;
        this.discount = discount;
        this.rewardUsed = rewardUsed;
        this.tip = tip;
        this.timePlaced = System.currentTimeMillis();
        this.status = "ACTIVE";
        this.subtotal = calculateSubtotal(items);
        this.tax = calculateTax(subtotal, discount, fulfillment.getFee());
        this.total = subtotal - discount + fulfillment.getFee() + tax + tip;
    }

    /** Order loaded back from orders.txt with every saved value. */
    public Order(int id, String username, long timePlaced, String status, Fulfillment fulfillment,
                 ArrayList<CartItem> items, double subtotal, double discount, String rewardUsed,
                 double tax, double tip, double total) {
        this.id = id;
        this.username = username;
        this.timePlaced = timePlaced;
        this.status = status;
        this.fulfillment = fulfillment;
        this.items = items;
        this.subtotal = subtotal;
        this.discount = discount;
        this.rewardUsed = rewardUsed;
        this.tax = tax;
        this.tip = tip;
        this.total = total;
    }

    public static double calculateSubtotal(ArrayList<CartItem> items) {
        double sum = 0;
        for (CartItem item : items) {
            sum += item.getLineTotal();
        }
        return sum;
    }

    public static double calculateTax(double subtotal, double discount, double deliveryFee) {
        double taxable = Math.max(0, subtotal - discount) + deliveryFee;
        return Math.round(taxable * TAX_RATE * 100) / 100.0;
    }

    public int getItemCount() {
        int count = 0;
        for (CartItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    /**
     * How many minutes this order is moved ahead of plain first-come, first-served.
     * Bigger tickets get up to 5 minutes. Small orders (1 to 3 items) get up to 2.25 minutes
     * because they are quick to make and clear the window faster.
     * Large orders (8+ items) lose a minute so they don't block several quick orders.
     */
    public double getPriorityBoost() {
        double priceBoost = Math.min(total, 60.0) / 60.0 * 5.0;
        int count = getItemCount();
        double sizeBoost = Math.max(0, 4 - count) * 0.75;
        if (count >= 8) {
            sizeBoost = -1.0;
        }
        return priceBoost + sizeBoost;
    }

    /** Minute the order was placed, minus its boost. Smaller means it gets made sooner. */
    public double getPriorityKey() {
        return timePlaced / 60000.0 - getPriorityBoost();
    }

    @Override
    public int compareTo(Order other) {
        int result = Double.compare(getPriorityKey(), other.getPriorityKey());
        if (result == 0) {
            result = Integer.compare(id, other.id);
        }
        return result;
    }

    public int getPointsEarned() {
        return (int) Math.floor(subtotal) * 10;
    }

    public String getTimeText() {
        return new SimpleDateFormat("MMM d, h:mm a").format(new Date(timePlaced));
    }

    public String toFileLine() {
        ArrayList<String> itemStrings = new ArrayList<String>();
        for (CartItem item : items) {
            itemStrings.add(item.toFileString());
        }
        return id + "|" + username + "|" + timePlaced + "|" + status + "|" + fulfillment.getType() + "|"
                + FileHelper.clean(fulfillment.getAddress()) + "|" + String.format("%.2f", fulfillment.getFee()) + "|"
                + String.format("%.2f", subtotal) + "|" + String.format("%.2f", discount) + "|" + rewardUsed + "|"
                + String.format("%.2f", tax) + "|" + String.format("%.2f", tip) + "|" + String.format("%.2f", total)
                + "|" + String.join(";", itemStrings) + "|" + phone + "|" + storeNumber + "|" + details;
    }

    public static Order fromFileLine(String line) {
        String[] p = line.split("\\|", -1);
        ArrayList<CartItem> items = new ArrayList<CartItem>();
        for (String text : p[13].split(";")) {
            if (text.length() > 0) {
                items.add(CartItem.fromFileString(text));
            }
        }
        Order order = new Order(Integer.parseInt(p[0]), p[1], Long.parseLong(p[2]), p[3], Fulfillment.fromFile(p[4], p[5]),
                items, Double.parseDouble(p[7]), Double.parseDouble(p[8]), p[9], Double.parseDouble(p[10]),
                Double.parseDouble(p[11]), Double.parseDouble(p[12]));
        if (p.length > 16) {                  // older orders don't have these
            order.setContact(p[14], p[15], p[16]);
        }
        return order;
    }

    public void setContact(String phone, String storeNumber, String details) {
        this.phone = phone;
        this.storeNumber = storeNumber;
        this.details = details;
    }

    public String getPhone() { return phone; }
    public String getStoreNumber() { return storeNumber; }
    public String getDetails() { return details; }

    /** How long it will be, or the later time the customer asked for. */
    public String getWaitText() {
        for (String later : new String[]{"30 minutes", "1 hour"}) {
            if (details.startsWith("In " + later)) {
                return (fulfillment.getType().equals("DELIVERY") ? "Arrives in about " : "Ready in about ") + later;
            }
        }
        return fulfillment.getWaitText();
    }
    public int getId() { return id; }
    public String getUsername() { return username; }
    public long getTimePlaced() { return timePlaced; }
    public String getStatus() { return status; }
    public Fulfillment getFulfillment() { return fulfillment; }
    public ArrayList<CartItem> getItems() { return items; }
    public double getSubtotal() { return subtotal; }
    public double getDiscount() { return discount; }
    public String getRewardUsed() { return rewardUsed; }
    public double getTax() { return tax; }
    public double getTip() { return tip; }
    public double getTotal() { return total; }
    public double getDeliveryFee() { return fulfillment.getFee(); }

    public void setStatus(String status) {
        this.status = status;
    }
}
