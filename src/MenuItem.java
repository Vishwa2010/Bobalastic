/**
 * Base class for everything sold at Bobablastic.
 * Drink and FoodItem extend this class and override the methods that differ.
 */
public abstract class MenuItem {
    private String name;
    private String category;
    private String subcategory;
    private double price;
    private String description;
    private String ingredients;
    private String allergens;
    private String imageFile;
    private boolean limitedEdition;
    private int stock;
    private String choiceLabel;
    private String[] choiceOptions;

    public MenuItem(String name, String category, String subcategory, double price, String description,
                    String ingredients, String allergens, String imageFile, boolean limitedEdition,
                    String choiceLabel, String[] choiceOptions) {
        this.name = name;
        this.category = category;
        this.subcategory = subcategory;
        this.price = price;
        this.description = description;
        this.ingredients = ingredients;
        this.allergens = allergens;
        this.imageFile = imageFile;
        this.limitedEdition = limitedEdition;
        this.choiceLabel = choiceLabel;
        this.choiceOptions = choiceOptions;
        this.stock = 20;
    }

    /** Short code saved in menu.txt so the right subclass is rebuilt on start-up. */
    public abstract String getTypeCode();

    /** One line under the item name on the menu screen. */
    public abstract String getMenuNote();

    /** Price of one unit with the chosen flavors. Drink overrides this for flavor upcharges. */
    public double getUnitPrice(java.util.ArrayList<String> flavors) {
        return price;
    }

    public double getUnitPrice() {
        return price;
    }

    /** The first topping is included; each one after it costs this much. */
    public static final double EXTRA_TOPPING = 0.75;

    /** How many real toppings are in text such as "Tapioca boba, Lychee jelly". */
    public static int countToppings(String toppings) {
        if (toppings.length() == 0 || toppings.equals("No topping") || toppings.equals("Plain")) return 0;
        return toppings.split(", ").length;
    }

    public static double toppingCharge(String toppings) {
        return Math.max(0, countToppings(toppings) - 1) * EXTRA_TOPPING;
    }

    public boolean hasChoice() {
        return choiceOptions != null && choiceOptions.length > 0;
    }

    public boolean isOutOfStock() {
        return stock <= 0;
    }

    /** Fields shared by every item, in the order used by menu.txt. */
    public String toFileLine() {
        String choices = choiceOptions == null ? "" : String.join(",", choiceOptions);
        return getTypeCode() + "|" + category + "|" + subcategory + "|" + name + "|" + String.format("%.2f", price)
                + "|" + description + "|" + ingredients + "|" + allergens + "|" + imageFile + "|" + limitedEdition
                + "|" + (choiceLabel == null ? "" : choiceLabel) + "|" + choices;
    }

    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getSubcategory() { return subcategory; }
    public double getPrice() { return price; }
    public String getDescription() { return description; }
    public String getIngredients() { return ingredients; }
    public String getAllergens() { return allergens; }
    public String getImageFile() { return imageFile; }
    public boolean isLimitedEdition() { return limitedEdition; }
    public int getStock() { return stock; }
    public String getChoiceLabel() { return choiceLabel; }
    public String[] getChoiceOptions() { return choiceOptions; }

    public void setPrice(double price) { this.price = price; }
    public void setLimitedEdition(boolean limitedEdition) { this.limitedEdition = limitedEdition; }

    public void setStock(int stock) {
        this.stock = Math.max(0, stock);
    }

    public void reduceStock(int amount) {
        setStock(stock - amount);
    }

    @Override
    public String toString() {
        return name + " (" + FileHelper.money(price) + ")";
    }
}
