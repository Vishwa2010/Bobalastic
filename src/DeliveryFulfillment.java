public class DeliveryFulfillment extends Fulfillment {
    public static final double DELIVERY_FEE = 4.99;
    private String address;

    public DeliveryFulfillment(String address) {
        this.address = address;
    }

    @Override
    public String getType() { return "DELIVERY"; }

    @Override
    public double getFee() { return DELIVERY_FEE; }

    @Override
    public int getWaitMinutes() { return 40; }

    @Override
    public String getWaitText() { return "Arrives in about 35 to 45 minutes"; }

    @Override
    public String getAddress() { return address; }
}
