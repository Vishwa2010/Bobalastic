import java.util.ArrayList;

/** One line of an order: an item, how many, and the options the customer picked. */
public class CartItem {
    private String itemName;
    private int quantity;
    private double unitPrice;
    private ArrayList<String> flavors;
    private String topping;
    private String choice;
    private boolean isDrink;

    /** Plain item with no options. */
    public CartItem(MenuItem item, int quantity) {
        this(item, quantity, new ArrayList<String>(), "", "");
    }

    /** Item with flavors, topping and a choice (overloaded constructor). */
    public CartItem(MenuItem item, int quantity, ArrayList<String> flavors, String topping, String choice) {
        this.itemName = item.getName();
        this.quantity = quantity;
        this.flavors = flavors;
        this.topping = topping;
        this.choice = choice;
        this.unitPrice = item.getUnitPrice(flavors) + MenuItem.toppingCharge(topping);
        if (choice.startsWith("Topping: ")) {          // dippers choose their toppings here
            this.unitPrice += MenuItem.toppingCharge(choice.substring("Topping: ".length()));
        }
        this.isDrink = item instanceof Drink;
    }

    /** Rebuilds a line that was saved in orders.txt (overloaded constructor). */
    public CartItem(String itemName, int quantity, double unitPrice, ArrayList<String> flavors, String topping,
                    String choice, boolean isDrink) {
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.flavors = flavors;
        this.topping = topping;
        this.choice = choice;
        this.isDrink = isDrink;
    }

    public double getLineTotal() {
        return unitPrice * quantity;
    }

    /** Text such as "Mango + Taro, Tapioca boba". */
    public String getOptionText() {
        StringBuilder text = new StringBuilder();
        if (flavors.size() > 0) {
            text.append(String.join(" + ", flavors));
        }
        if (choice != null && choice.length() > 0) {
            if (text.length() > 0) text.append(", ");
            text.append(choice);
        }
        if (topping != null && topping.length() > 0) {
            if (text.length() > 0) text.append(", ");
            text.append(topping);
        }
        return text.toString();
    }

    /** name~qty~unitPrice~flavor+flavor~topping~choice~D/F */
    public String toFileString() {
        return itemName + "~" + quantity + "~" + String.format("%.2f", unitPrice) + "~" + String.join("+", flavors)
                + "~" + topping + "~" + choice + "~" + (isDrink ? "D" : "F");
    }

    public static CartItem fromFileString(String text) {
        String[] parts = text.split("~", -1);
        ArrayList<String> flavors = new ArrayList<String>();
        if (parts[3].length() > 0) {
            for (String flavor : parts[3].split("\\+")) {
                flavors.add(flavor);
            }
        }
        return new CartItem(parts[0], Integer.parseInt(parts[1]), Double.parseDouble(parts[2]), flavors,
                parts[4], parts[5], parts[6].equals("D"));
    }

    public String getItemName() { return itemName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public ArrayList<String> getFlavors() { return flavors; }
    public String getTopping() { return topping; }
    public String getChoice() { return choice; }
    public boolean isDrink() { return isDrink; }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(1, quantity);
    }
}
