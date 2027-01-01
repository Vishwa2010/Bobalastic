import java.util.ArrayList;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * Loads the menu from Data/menu.txt and stock counts from Data/stock.txt, and saves changes back.
 * ArrayList keeps the display order and gives fast index access for drawing.
 * HashMap gives constant-time lookup by name when orders subtract stock.
 */
public class MenuManager {
    /** Fixed list of menu sections, so a plain array is enough. */
    public static final String[] SECTIONS = {"Teas", "Specialty", "Blended", "Treats", "Hot Dogs",
            "Fries & Nachos", "Bowls & Bites", "Smoothie Bowls", "Dippers & Churros"};

    /** An item is flagged on the staff Alerts screen when this many or fewer are left. */
    public static final int LOW_STOCK = 5;

    private ArrayList<MenuItem> items = new ArrayList<MenuItem>();
    private HashMap<String, MenuItem> byName = new HashMap<String, MenuItem>();

    public MenuManager() {
        load();
    }

    public void load() {
        items.clear();
        byName.clear();
        for (String line : FileHelper.readLines("menu.txt")) {
            MenuItem item = parse(line);
            if (item != null) {
                add(item);
            }
        }
        for (String line : FileHelper.readLines("stock.txt")) {
            String[] parts = line.split("\\|");
            MenuItem item = byName.get(parts[0]);
            if (item != null && parts.length > 1) {
                item.setStock(Integer.parseInt(parts[1].trim()));
            }
        }
    }

    private MenuItem parse(String line) {
        String[] p = line.split("\\|", -1);
        try {
            String[] choices = p[11].length() == 0 ? new String[0] : p[11].split(",");
            boolean limited = Boolean.parseBoolean(p[9]);
            double price = Double.parseDouble(p[4]);
            if (p[0].equals("DRINK")) {
                String[] flavors = p[14].length() == 0 ? new String[0] : p[14].split(",");
                return new Drink(p[3], p[1], p[2], price, p[5], p[6], p[7], p[8], limited, p[10], choices,
                        Integer.parseInt(p[12]), p[13], flavors);
            }
            return new FoodItem(p[3], p[1], p[2], price, p[5], p[6], p[7], p[8], limited, p[10], choices);
        } catch (RuntimeException e) {
            System.out.println("Skipped a menu line that could not be read: " + line);
            return null;
        }
    }

    public void add(MenuItem item) {
        items.add(item);
        byName.put(item.getName(), item);
    }

    public void remove(MenuItem item) {
        items.remove(item);
        byName.remove(item.getName());
    }

    public boolean nameTaken(String name) {
        return byName.containsKey(name);
    }

    /**
     * Items with LOW_STOCK or fewer left, emptiest first. Every low item goes into a PriorityQueue
     * (ordered by StockAlert.compareTo) and is polled back out, so the most urgent comes out first.
     */
    public ArrayList<StockAlert> getLowStock() {
        PriorityQueue<StockAlert> queue = new PriorityQueue<StockAlert>();
        for (MenuItem item : items) {
            if (item.getStock() <= LOW_STOCK) queue.add(new StockAlert(item));
        }
        ArrayList<StockAlert> sorted = new ArrayList<StockAlert>();
        while (!queue.isEmpty()) {
            sorted.add(queue.poll());
        }
        return sorted;
    }

    public MenuItem find(String name) {
        return byName.get(name);
    }

    public ArrayList<MenuItem> getItems() {
        return items;
    }

    public ArrayList<MenuItem> getSection(String section) {
        ArrayList<MenuItem> result = new ArrayList<MenuItem>();
        for (MenuItem item : items) {
            if (item.getSubcategory().equals(section)) {
                result.add(item);
            }
        }
        return result;
    }

    public static String categoryFor(String section) {
        if (section.equals("Hot Dogs") || section.equals("Fries & Nachos") || section.equals("Bowls & Bites")) {
            return "Snacks";
        }
        if (section.equals("Smoothie Bowls") || section.equals("Dippers & Churros")) {
            return "Desserts";
        }
        return "Drinks";
    }

    /** Subtracts sold quantities and saves stock.txt. */
    public void subtractStock(ArrayList<CartItem> cart) {
        for (CartItem line : cart) {
            MenuItem item = byName.get(line.getItemName());
            if (item != null) {
                item.reduceStock(line.getQuantity());
            }
        }
        saveStock();
    }

    public void saveMenu() {
        ArrayList<String> lines = new ArrayList<String>();
        for (MenuItem item : items) {
            lines.add(item.toFileLine());
        }
        FileHelper.writeLines("menu.txt", lines);
    }

    public void saveStock() {
        ArrayList<String> lines = new ArrayList<String>();
        for (MenuItem item : items) {
            lines.add(item.getName() + "|" + item.getStock());
        }
        FileHelper.writeLines("stock.txt", lines);
    }
}
