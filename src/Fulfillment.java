/** How an order gets to the customer. PickupFulfillment and DeliveryFulfillment override the details. */
public abstract class Fulfillment {
    public abstract String getType();
    public abstract double getFee();
    public abstract String getWaitText();
    public abstract int getWaitMinutes();

    public String getAddress() {
        return "";
    }

    /** Builds the right subclass from the values saved in orders.txt. */
    public static Fulfillment fromFile(String type, String address) {
        if (type.equals("DELIVERY")) {
            return new DeliveryFulfillment(address);
        }
        return new PickupFulfillment();
    }

    @Override
    public String toString() {
        return getType().equals("DELIVERY") ? "Delivery to " + getAddress() : "Pickup at the truck";
    }
}
