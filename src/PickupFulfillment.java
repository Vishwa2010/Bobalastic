public class PickupFulfillment extends Fulfillment {
    @Override
    public String getType() { return "PICKUP"; }

    @Override
    public double getFee() { return 0; }

    @Override
    public int getWaitMinutes() { return 12; }

    @Override
    public String getWaitText() { return "Ready in about 10 to 15 minutes"; }
}
