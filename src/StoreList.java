import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Scanner;

/**
 * Every location, read from Images/map/stores.txt, plus search.
 * Data/store_menus.txt can list what a store does not sell, one "storeNumber|Item Name" per line.
 * Data/store_passwords.txt holds each store's staff password as a SHA-256 hash, one "storeNumber|hash" per line.
 */
public class StoreList {
    private static final String[][] STATES = {{"OR", "oregon"}, {"WA", "washington"}, {"CA", "california"},
            {"NV", "nevada"}, {"AZ", "arizona"}, {"TX", "texas"}, {"MO", "missouri"}, {"FL", "florida"}};

    private ArrayList<Store> stores = new ArrayList<Store>();
    private HashMap<String, HashSet<String>> notSold = new HashMap<String, HashSet<String>>();
    private HashMap<String, String> passwordHashes = new HashMap<String, String>();   // store number -> hash

    public StoreList() {
        try (InputStream in = StoreList.class.getResourceAsStream("/Images/map/stores.txt")) {
            if (in != null) {
                Scanner lines = new Scanner(in, "UTF-8");
                while (lines.hasNextLine()) {
                    String line = lines.nextLine();
                    if (!line.startsWith("#")) stores.add(new Store(line.split("\\|"), stores.size()));
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read the store list: " + e.getMessage());
        }
        for (String line : FileHelper.readLines("store_menus.txt")) {
            String[] parts = line.split("\\|");
            if (parts.length != 2) continue;
            if (!notSold.containsKey(parts[0].trim())) notSold.put(parts[0].trim(), new HashSet<String>());
            notSold.get(parts[0].trim()).add(parts[1].trim().toLowerCase());
        }
        loadPasswords();
    }

    private void loadPasswords() {
        for (String line : FileHelper.readLines("store_passwords.txt")) {
            String[] parts = line.split("\\|");
            if (parts.length == 2) passwordHashes.put(parts[0].trim(), parts[1].trim());
        }
    }

    /** True only if this store has a password on file and the typed one matches it. */
    public boolean checkPassword(Store store, String typed) {
        if (store == null || !passwordHashes.containsKey(store.getNumber())) return false;
        return passwordHashes.get(store.getNumber()).equals(PasswordUtil.hashPassword(typed));
    }

    public ArrayList<Store> getAll() {
        return stores;
    }

    /** The store with this number, or null if there isn't one. */
    public Store findByNumber(String number) {
        for (Store store : stores) {
            if (store.getNumber().equals(number.trim())) return store;
        }
        return null;
    }

    public boolean sells(Store store, String itemName) {
        if (store == null || !notSold.containsKey(store.getNumber())) return true;
        return !notSold.get(store.getNumber()).contains(itemName.toLowerCase());
    }

    private static String stateName(String code) {
        for (String[] state : STATES) {
            if (state[0].equals(code)) return state[1];
        }
        return "";
    }

    /** Stores matching every word typed: number, name, street, city, state or zip code. */
    public ArrayList<Store> search(String query) {
        ArrayList<Store> found = new ArrayList<Store>();
        String[] words = query.trim().toLowerCase().split("\\s+");
        for (Store store : stores) {
            String text = (store.getTitle() + " " + store.getStreet() + " " + store.getCityLine() + " "
                    + stateName(store.getState())).toLowerCase();
            boolean all = true;
            for (String word : words) {
                boolean isState = word.length() == 2 && stateName(word.toUpperCase()).length() > 0;
                if (isState ? !store.getState().equalsIgnoreCase(word) : !text.contains(word)) all = false;
            }
            if (all) found.add(store);
        }
        return found;
    }
}
