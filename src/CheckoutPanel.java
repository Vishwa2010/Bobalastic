import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;

/**
 * Checkout without an account: the cart, where to get it, your name and phone,
 * pickup or delivery, a note, tip, how you'll pay, and the itemized total.
 */
public class CheckoutPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final double[] TIP_RATES = {0, 0.15, 0.18, 0.20};

    private BobaButton storeButton = new BobaButton("Choose a location", 48, 0, 190, 42, Theme.INK, Theme.WHITE);
    private TextBox nameBox = new TextBox("Name for the order", 48, 0, 290, 44, 30);
    private TextBox phoneBox = new TextBox("Phone number", 350, 0, 290, 44, 20);
    private ChipButton pickupChip = new ChipButton("Pickup", 48, 0, 90);
    private ChipButton deliveryChip = new ChipButton("Delivery", 146, 0, 100);
    private TextBox addressBox = new TextBox("Street address, city and ZIP", 48, 0, 592, 44, 80);
    private ChipButton[] timeChips = {new ChipButton("As soon as possible", 48, 0, 160),
            new ChipButton("In 30 minutes", 216, 0, 126), new ChipButton("In 1 hour", 350, 0, 100)};
    private TextBox noteBox = new TextBox("Less ice, extra napkins... (optional)", 48, 0, 592, 44, 80);
    private ChipButton[] tipChips = {new ChipButton("No tip", 48, 0, 76), new ChipButton("15%", 132, 0, 62),
            new ChipButton("18%", 202, 0, 62), new ChipButton("20%", 272, 0, 62),
            new ChipButton("Other amount", 342, 0, 116)};
    private TextBox tipBox = new TextBox("0.00", 470, 0, 100, 36, 6);
    private ChipButton[] payChips = {new ChipButton("Card", 48, 0, 90), new ChipButton("Cash", 146, 0, 90)};
    private TextBox[] boxes = {nameBox, phoneBox, addressBox, noteBox, tipBox};
    private BobaButton placeButton = new BobaButton("Place order", 720, 560, 300, 54);
    private BobaButton browseButton = new BobaButton("Browse the menu", 48, 220, 200, 50);

    private ArrayList<Rectangle> removeBoxes = new ArrayList<Rectangle>();
    private int tipIndex;
    private String message = "";

    public CheckoutPanel(BobaApp app) {
        super(app);
        tipBox.setNumbersOnly(true);
        pickupChip.setSelected(true);
        timeChips[0].setSelected(true);
        payChips[0].setSelected(true);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        message = "";
        focus(null);
        addressBox.setVisible(deliveryChip.isSelected());
        selectTip(tipIndex);
    }

    private void focus(TextBox box) {
        for (TextBox each : boxes) each.setFocused(each == box);
    }

    private void selectTip(int index) {
        tipIndex = index;
        for (int i = 0; i < tipChips.length; i++) {
            tipChips[i].setSelected(i == index);
        }
        tipBox.setVisible(index == 4);
    }

    private static void selectOnly(ChipButton[] chips, ChipButton picked) {
        for (ChipButton chip : chips) chip.setSelected(chip == picked);
    }

    private Fulfillment currentFulfillment() {
        if (deliveryChip.isSelected()) {
            return new DeliveryFulfillment(FileHelper.clean(addressBox.getText()));
        }
        return new PickupFulfillment();
    }

    private double tip() {
        if (tipIndex == 4) {
            try {
                return Math.round(Double.parseDouble(tipBox.getText()) * 100) / 100.0;
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return Math.round(Order.calculateSubtotal(app.getCart()) * TIP_RATES[tipIndex] * 100) / 100.0;
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.CHECKOUT);
        ArrayList<CartItem> cart = app.getCart();

        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString("Checkout", 48, 140);

        if (cart.size() == 0) {
            setContentHeight(Theme.HEIGHT);
            g.setFont(Theme.LEAD);
            g.setColor(Theme.INK_SOFT);
            g.drawString("Your order is empty. Pick something from the menu.", 48, 190);
            browseButton.draw(g);
            return;
        }
        int y = drawCartRows(g, cart);
        setContentHeight(drawDetails(g, y));
        drawSummary(g, cart);
    }

    /** Returns the y where the rest of the form starts, which depends on how long the cart is. */
    private int drawCartRows(Graphics2D g, ArrayList<CartItem> cart) {
        removeBoxes.clear();
        int y = 194;
        for (CartItem line : cart) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.INK);
            g.drawString(line.getQuantity() + " \u00d7  " + line.getItemName(), 48, y);
            drawRight(g, FileHelper.money(line.getLineTotal()), 560, y);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.MUTED);
            int extra = (lineCount(g.getFontMetrics(), line.getOptionText(), 470) - 1) * 18;
            drawWrapped(g, line.getOptionText(), 48, y + 22, 470, 18);
            Rectangle remove = new Rectangle(584, y - 15, 60, 22);
            if (isHover(remove)) BobaButton.markPointerOver();
            g.setColor(isHover(remove) ? Theme.TOMATO : Theme.MUTED);
            g.drawString("Remove", 588, y);
            removeBoxes.add(remove);
            g.setColor(Theme.LINE);
            g.drawLine(48, y + 40 + extra, 640, y + 40 + extra);
            y += 68 + extra;
        }
        return y + 14;
    }

    private int heading(Graphics2D g, String text, int y) {
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(text, 48, y);
        return y + 16;
    }

    private void chips(Graphics2D g, ChipButton[] chips, int y) {
        for (ChipButton chip : chips) {
            chip.moveTo(chip.getBounds().x, y);
            chip.draw(g);
        }
    }

    /** Everything we need to ask. Returns the height of the page. */
    private int drawDetails(Graphics2D g, int top) {
        Store store = app.getStore();
        int y = heading(g, "Location", top);
        if (store != null) {
            StoreBanner.draw(g, store, app.getStores().getAll(), 48, y, 600);
            y += 118;
        }
        storeButton.setLabel(store == null ? "Choose a location" : "Change location");
        storeButton.moveTo(48, y);
        storeButton.draw(g);
        y += 90;

        y = heading(g, "Your details", y);
        nameBox.moveTo(48, y);
        phoneBox.moveTo(350, y);
        nameBox.draw(g);
        phoneBox.draw(g);
        y += 90;

        y = heading(g, "Pickup or delivery", y);
        chips(g, new ChipButton[]{pickupChip, deliveryChip}, y);
        Fulfillment f = currentFulfillment();
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(f.getFee() > 0 ? FileHelper.money(f.getFee()) + " delivery fee" : "No fee", 260, y + 20);
        y += 46;
        if (deliveryChip.isSelected()) {
            addressBox.moveTo(48, y);
            addressBox.draw(g);
            y += 56;
        }
        chips(g, timeChips, y);
        y += 82;

        y = heading(g, "Note for the crew", y);
        noteBox.moveTo(48, y);
        noteBox.draw(g);
        y += 88;

        y = heading(g, "Tip", y);
        chips(g, tipChips, y);
        tipBox.moveTo(470, y - 3);
        tipBox.draw(g);
        y += 80;

        y = heading(g, "Pay when you get it", y);
        chips(g, payChips, y);
        return y + 90;
    }

    private void drawSummary(Graphics2D g, ArrayList<CartItem> cart) {
        int x = 692;
        int w = 360;
        int top = 104 + getScroll();
        Theme.card(g, x, top, w, 450);
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString("Summary", x + 24, top + 44);

        double subtotal = Order.calculateSubtotal(cart);
        Fulfillment f = currentFulfillment();
        double tax = Order.calculateTax(subtotal, 0, f.getFee());
        double tip = tip();
        double total = subtotal + f.getFee() + tax + tip;

        int y = top + 90;
        y = summaryLine(g, "Subtotal", FileHelper.money(subtotal), x, w, y);
        if (f.getFee() > 0) {
            y = summaryLine(g, "Delivery fee", FileHelper.money(f.getFee()), x, w, y);
        }
        y = summaryLine(g, "Sales tax (8.25%)", FileHelper.money(tax), x, w, y);
        y = summaryLine(g, "Tip", FileHelper.money(tip), x, w, y);
        g.setColor(Theme.LINE);
        g.drawLine(x + 24, y - 8, x + w - 24, y - 8);
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Total", x + 24, y + 32);
        drawRight(g, FileHelper.money(total), x + w - 24, y + 32);

        placeButton.moveTo(x + 30, top + 310);
        placeButton.setLabel("Place order for " + FileHelper.money(total));
        placeButton.draw(g);
        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.TOMATO);
            drawWrapped(g, message, x + 24, top + 396, w - 48, 18);
        }
    }

    private int summaryLine(Graphics2D g, String label, String amount, int x, int w, int y) {
        g.setFont(Theme.BODY);
        g.setColor(Theme.INK_SOFT);
        g.drawString(label, x + 24, y);
        g.setColor(Theme.INK);
        drawRight(g, amount, x + w - 24, y);
        return y + 30;
    }

    /** Says what is missing and puts the cursor there. */
    private void ask(String text, TextBox box) {
        message = text;
        focus(box);
        if (box != null) scrollTo(box.getBounds().y - 300);
    }

    private void placeOrder() {
        ArrayList<CartItem> cart = app.getCart();
        Store store = app.getStore();
        String name = FileHelper.clean(nameBox.getText());
        String phone = FileHelper.clean(phoneBox.getText());
        if (store == null) {
            ask("Choose a location first.", null);
            scrollTo(0);
            return;
        }
        if (name.length() < 2) {
            ask("Tell us a name for the order.", nameBox);
            return;
        }
        if (phone.replaceAll("[^0-9]", "").length() < 10) {
            ask("Add a 10 digit phone number so we can reach you.", phoneBox);
            return;
        }
        if (deliveryChip.isSelected() && addressBox.getText().trim().length() < 8) {
            ask("Add a full delivery address.", addressBox);
            return;
        }
        for (CartItem line : cart) {
            MenuItem item = app.getMenu().find(line.getItemName());
            if (item == null || app.quantityInCart(line.getItemName()) > item.getStock()) {
                message = line.getItemName() + " sold out while you were ordering. Remove it to continue.";
                return;
            }
            if (!app.getStores().sells(store, line.getItemName())) {
                message = store.getName() + " doesn't sell " + line.getItemName() + ". Remove it to continue.";
                return;
            }
        }
        String details = "";
        for (ChipButton chip : timeChips) {
            if (chip.isSelected()) details = chip.getLabel();
        }
        details += payChips[0].isSelected() ? ", paying by card" : ", paying cash";
        if (noteBox.getText().trim().length() > 0) details += ". " + FileHelper.clean(noteBox.getText());

        Order order = new Order(app.getOrders().takeNextId(), name, new ArrayList<CartItem>(cart),
                currentFulfillment(), 0, "", tip());
        order.setContact(phone, store.getNumber(), details);
        app.getMenu().subtractStock(cart);
        app.getOrders().placeOrder(order);
        app.getAnalytics().recalculate();
        app.setLastOrder(order);
        cart.clear();
        noteBox.clear();
        app.show(BobaApp.RECEIPT);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        if (handleHeaderClick(x, e.getY())) return;
        int y = pageY(e);
        if (app.getCart().size() == 0) {
            if (browseButton.contains(x, y)) app.show(BobaApp.MENU);
            return;
        }
        for (int i = 0; i < removeBoxes.size(); i++) {
            if (removeBoxes.get(i).contains(x, y)) {
                app.getCart().remove(i);
                message = "";
                repaint();
                return;
            }
        }
        if (storeButton.contains(x, y)) {
            app.show(BobaApp.STORES);
            return;
        }
        for (TextBox box : boxes) {
            if (box.contains(x, y)) focus(box);
        }
        if (pickupChip.contains(x, y) || deliveryChip.contains(x, y)) {
            boolean delivery = deliveryChip.contains(x, y);
            deliveryChip.setSelected(delivery);
            pickupChip.setSelected(!delivery);
            addressBox.setVisible(delivery);
            if (delivery) focus(addressBox);
        }
        for (ChipButton chip : timeChips) {
            if (chip.contains(x, y)) selectOnly(timeChips, chip);
        }
        for (ChipButton chip : payChips) {
            if (chip.contains(x, y)) selectOnly(payChips, chip);
        }
        for (int i = 0; i < tipChips.length; i++) {
            if (tipChips[i].contains(x, y)) {
                selectTip(i);
                if (i == 4) focus(tipBox);
            }
        }
        if (placeButton.contains(x, y)) placeOrder();
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        placeButton.setPressed(placeButton.contains(e.getX(), pageY(e)));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        placeButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyTyped(KeyEvent e) {
        for (TextBox box : boxes) box.keyTyped(e);
        repaint();
    }

    /** Tab moves to the next box that is showing. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_TAB) {
            int at = -1;
            for (int i = 0; i < boxes.length; i++) {
                if (boxes[i].isFocused()) at = i;
            }
            for (int step = 1; step <= boxes.length; step++) {
                TextBox next = boxes[(at + step) % boxes.length];
                if (next.isVisible()) {
                    focus(next);
                    scrollTo(next.getBounds().y - 300);
                    break;
                }
            }
        } else {
            for (TextBox box : boxes) box.keyPressed(e);
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
