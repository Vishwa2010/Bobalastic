/** Savory snacks and desserts. These have no flavors, but some ask for one choice. */
public class FoodItem extends MenuItem {

    public FoodItem(String name, String category, String subcategory, double price, String description,
                    String ingredients, String allergens, String imageFile, boolean limitedEdition,
                    String choiceLabel, String[] choiceOptions) {
        super(name, category, subcategory, price, description, ingredients, allergens, imageFile, limitedEdition,
                choiceLabel, choiceOptions);
    }

    /** Overloaded constructor for food the business adds from the dashboard. */
    public FoodItem(String name, String category, String subcategory, double price, String description) {
        this(name, category, subcategory, price, description, "See staff for details", "Ask staff",
                "", false, "", new String[0]);
    }

    @Override
    public String getTypeCode() {
        return "FOOD";
    }

    @Override
    public String getMenuNote() {
        if (hasChoice()) {
            return "Choose " + getChoiceLabel().toLowerCase();
        }
        return getCategory().equals("Desserts") ? "Sweet" : "Savory";
    }
}
