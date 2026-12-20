import java.util.ArrayList;

/**
 * A drink. Some drinks let the customer pick up to two flavors, some pick one,
 * and some come with a fixed flavor that cannot be changed.
 */
public class Drink extends MenuItem {
    public static final String[] TOPPINGS = {"Tapioca boba", "Strawberry popping boba", "Mango popping boba",
            "Lychee jelly", "No topping"};

    private int maxFlavors;
    private String fixedFlavor;
    private String[] flavorOptions;

    public Drink(String name, String category, String subcategory, double price, String description,
                 String ingredients, String allergens, String imageFile, boolean limitedEdition,
                 String choiceLabel, String[] choiceOptions, int maxFlavors, String fixedFlavor, String[] flavorOptions) {
        super(name, category, subcategory, price, description, ingredients, allergens, imageFile, limitedEdition,
                choiceLabel, choiceOptions);
        this.maxFlavors = maxFlavors;
        this.fixedFlavor = fixedFlavor;
        this.flavorOptions = flavorOptions;
    }

    /** Overloaded constructor for drinks the business adds from the dashboard (fixed flavor, no choices). */
    public Drink(String name, String subcategory, double price, String description) {
        this(name, "Drinks", subcategory, price, description, "See staff for details", "Ask staff",
                "", false, "", new String[0], 0, name, new String[0]);
    }

    @Override
    public String getTypeCode() {
        return "DRINK";
    }

    @Override
    public String getMenuNote() {
        if (maxFlavors == 2) {
            return "Pick up to 2 flavors";
        } else if (maxFlavors == 1) {
            return "Pick 1 flavor";
        }
        return "Comes as " + fixedFlavor.toLowerCase();
    }

    /** Adds the extra charge for flavors such as Avocado (+$1.00). */
    @Override
    public double getUnitPrice(ArrayList<String> flavors) {
        double total = getPrice();
        for (String option : flavorOptions) {
            if (flavors.contains(flavorName(option))) {
                total += flavorUpcharge(option);
            }
        }
        return total;
    }

    @Override
    public String toFileLine() {
        return super.toFileLine() + "|" + maxFlavors + "|" + fixedFlavor + "|" + String.join(",", flavorOptions);
    }

    /** Options are stored like "Avocado+1.00". This returns "Avocado". */
    public static String flavorName(String option) {
        int plus = option.indexOf('+');
        return plus < 0 ? option : option.substring(0, plus);
    }

    public static double flavorUpcharge(String option) {
        int plus = option.indexOf('+');
        return plus < 0 ? 0 : Double.parseDouble(option.substring(plus + 1));
    }

    public int getMaxFlavors() { return maxFlavors; }
    public String getFixedFlavor() { return fixedFlavor; }
    public String[] getFlavorOptions() { return flavorOptions; }
}
