import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.HashMap;
import javax.swing.JFrame;
import javax.swing.JPanel;

/**
 * Builds the window, the shared data, and the CardLayout that holds every screen.
 */
public class BobaApp {
    public static final String WELCOME = "WELCOME";
    public static final String ABOUT = "ABOUT";
    public static final String CONTACT = "CONTACT";
    public static final String STORES = "STORES";
    public static final String BIZ_MESSAGES = "BIZ_MESSAGES";
    public static final String LOGIN = "LOGIN";
    public static final String MENU = "MENU";
    public static final String ITEM = "ITEM";
    public static final String CHECKOUT = "CHECKOUT";
    public static final String RECEIPT = "RECEIPT";
    public static final String REVIEWS = "REVIEWS";
    public static final String BIZ_QUEUE = "BIZ_QUEUE";
    public static final String BIZ_REVIEWS = "BIZ_REVIEWS";
    public static final String BIZ_MENU = "BIZ_MENU";
    public static final String BIZ_SALES = "BIZ_SALES";
    public static final String BIZ_ALERTS = "BIZ_ALERTS";

    private CardLayout cards = new CardLayout();
    private JPanel container = new JPanel(cards);
    private HashMap<String, BasePanel> screens = new HashMap<String, BasePanel>();

    private MenuManager menu = new MenuManager();
    private StoreList stores = new StoreList();
    private Store store;                // the location whose menu is being looked at
    private Store staffStore;           // the location the signed-in staff member works at; null when nobody is signed in
    private OrderManager orders = new OrderManager();
    private ReviewManager reviews = new ReviewManager();
    private SalesAnalytics analytics = new SalesAnalytics();

    /** Cart lines in the order the customer added them; ArrayList for fast index access while drawing. */
    private ArrayList<CartItem> cart = new ArrayList<CartItem>();
    private MenuItem selectedItem;
    private BasePanel current;
    private Order lastOrder;
    private MenuItem itemToEdit;       // set when an alert sends staff to the menu editor
    private Review reviewToOpen;       // set when an alert sends staff to the review desk

    public BobaApp() {
        addScreen(new WelcomePanel(this), WELCOME);
        addScreen(new LoginPanel(this), LOGIN);
        addScreen(new AboutPanel(this), ABOUT);
        addScreen(new ContactPanel(this), CONTACT);
        addScreen(new StoresPanel(this), STORES);
        addScreen(new MessagesPanel(this), BIZ_MESSAGES);
        addScreen(new MenuPanel(this), MENU);
        addScreen(new ItemPanel(this), ITEM);
        addScreen(new CheckoutPanel(this), CHECKOUT);
        addScreen(new ReceiptPanel(this), RECEIPT);
        addScreen(new ReviewPanel(this), REVIEWS);
        addScreen(new QueuePanel(this), BIZ_QUEUE);
        addScreen(new ReviewDeskPanel(this), BIZ_REVIEWS);
        addScreen(new MenuEditorPanel(this), BIZ_MENU);
        addScreen(new SalesPanel(this), BIZ_SALES);
        addScreen(new AlertsPanel(this), BIZ_ALERTS);

        JFrame frame = new JFrame("Bobablastic");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(container);
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        show(WELCOME);
    }

    private void addScreen(BasePanel panel, String name) {
        screens.put(name, panel);
        container.add(panel, name);
    }

    /** Switches screens: refreshes the screen, then cards.show(container, name). */
    public void show(String name) {
        BasePanel panel = screens.get(name);
        java.awt.image.BufferedImage old = null;
        if (current != null && current != panel) {
            old = current.snapshot();
            current.onHide();
        }
        current = panel;
        panel.resetScroll();
        panel.comeFrom(old);
        panel.onShow();
        cards.show(container, name);
        panel.requestFocusInWindow();
        panel.repaint();
    }

    public void openItem(MenuItem item) {
        selectedItem = item;
        show(ITEM);
    }

    /** Opens an item with its photo flying from the card that was clicked (screen coordinates). */
    public void openItem(MenuItem item, java.awt.Rectangle from) {
        selectedItem = item;
        BasePanel panel = screens.get(ITEM);
        java.awt.image.BufferedImage old = current.snapshot();
        current.onHide();
        current = panel;
        panel.resetScroll();
        panel.flyIn(old, ImageStore.forItem(item), from, new java.awt.Rectangle(58, 140, 420, 460));
        panel.onShow();
        cards.show(container, ITEM);
        panel.requestFocusInWindow();
        panel.repaint();
    }

    /** The Order button: pick a location first, then items, then check out. */
    public void order() {
        show(store == null || cart.isEmpty() ? STORES : CHECKOUT);
    }

    /** How many of this item are already in the cart, so the customer can't order more than the stock. */
    public int quantityInCart(String itemName) {
        int count = 0;
        for (CartItem line : cart) {
            if (line.getItemName().equals(itemName)) {
                count += line.getQuantity();
            }
        }
        return count;
    }

    public int getCartCount() {
        int count = 0;
        for (CartItem line : cart) {
            count += line.getQuantity();
        }
        return count;
    }

    public MenuManager getMenu() { return menu; }
    public StoreList getStores() { return stores; }
    public Store getStore() { return store; }
    public void setStore(Store store) { this.store = store; }
    public Store getStaffStore() { return staffStore; }
    public void setStaffStore(Store staffStore) { this.staffStore = staffStore; }
    public OrderManager getOrders() { return orders; }
    public ReviewManager getReviews() { return reviews; }
    public SalesAnalytics getAnalytics() { return analytics; }
 
