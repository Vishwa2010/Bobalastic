import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

/**
 * One item up close: photo, ingredients, allergens and every option it allows.
 * For drinks, the photo updates to show the flavors picked.
 */
public class ItemPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final int LEFT = 540;
    private static final int RIGHT = 1052;

    private MenuItem item;
    private ArrayList<ChipButton> flavorChips = new ArrayList<ChipButton>();
    private ArrayList<ChipButton> choiceChips = new ArrayList<ChipButton>();
    private ArrayList<ChipButton> toppingChips = new ArrayList<ChipButton>();
    private ArrayList<String> pickedFlavors = new ArrayList<String>();   // keeps the order they were picked
    private int quantity = 1;
    private String message = "";
    private boolean messageIsError;

    private int detailsY, flavorLabelY, choiceLabelY, toppingLabelY, quantityY;
    private ChipButton minusChip = new ChipButton("-", 0, 0, 40);
    private ChipButton plusChip = new ChipButton("+", 0, 0, 40);
    private BobaButton addButton = new BobaButton("Add to order", 0, 0, 220, 50, Theme.RED, Theme.WHITE);
    private BobaButton checkoutButton = new BobaButton("Go to checkout", 0, 0, 148, 50, Theme.INK, Theme.WHITE);
    private LinkButton backLink = new LinkButton("Back to menu", 48, 90, Theme.INK_SOFT);

    public ItemPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        item = app.getSelectedItem();
        quantity = 1;
        message = "";
        messageIsError = false;
        pickedFlavors.clear();
        flavorChips.clear();
        choiceChips.clear();
        toppingChips.clear();

        FontMetrics lead = getFontMetrics(Theme.LEAD);
        int y = 190 + lineCount(lead, item.getDescription(), RIGHT - LEFT) * 27 + 30;

        if (item.hasChoice()) {
            choiceLabelY = y;
            y = layoutChips(choiceChips, item.getChoiceOptions(), y + 12, Theme.INK);
            choiceChips.get(0).setSelected(true);
            y += 30;
        }
        if (item instanceof Drink) {
            Drink drink = (Drink) item;
            flavorLabelY = y;
            if (drink.getMaxFlavors() > 0) {
                String[] labels = new String[drink.getFlavorOptions().length];
                for (int i = 0; i < labels.length; i++) {
                    String option = drink.getFlavorOptions()[i];
                    double extra = Drink.flavorUpcharge(option);
                    labels[i] = Drink.flavorName(option) + (extra > 0 ? " +" + FileHelper.money(extra) : "");
                }
                y = layoutChips(flavorChips, labels, y + 12, Theme.INK);
            } else {
                y += 8;
            }
            y += 30;
            toppingLabelY = y;
            y = layoutChips(toppingChips, Drink.TOPPINGS, y + 12, Theme.INK);
            toppingChips.get(0).setSelected(true);
            y += 22;
        }
        quantityY = y + 6;
        minusChip.moveTo(LEFT, quantityY + 10);
        plusChip.moveTo(LEFT + 80, quantityY + 10);
        addButton.moveTo(LEFT + 134, quantityY);
        checkoutButton.moveTo(LEFT + 364, quantityY);
    }

    /** Places chips left to right, wrapping to a new row. Returns the y below the last row. */
    private int layoutChips(ArrayList<ChipButton> chips, String[] labels, int y, java.awt.Color accent) {
        FontMetrics fm = getFontMetrics(Theme.SMALL_BOLD);
        int x = LEFT;
        for (String label : labels) {
            int w = fm.stringWidth(label) + 26;
            if (x + w > RIGHT) {
                x = LEFT;
                y += 38;
            }
            chips.add(new ChipButton(label, x, y, w, accent));
            x += w + 8;
        }
        return y + 30;
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.ITEM);
        backLink.draw(g);

        // photo, changed to match the flavors picked
        BufferedImage base = ImageStore.forItem(item);
        BufferedImage shown = FlavorPreview.create(item.getName(), base, pickedFlavors);
        Theme.card(g, 48, 130, 440, 480);
        if (!isFlying()) ImageStore.drawProduct(g, shown, 58, 140, 420, 460, Theme.MIST_DARK);
        if (item.isOutOfStock()) {
            MenuPanel.drawOutOfStock(g, 58, 540, 420);
        }
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        if (pickedFlavors.size() > 0) {
            g.drawString("Preview with " + String.join(" and ", pickedFlavors).toLowerCase()
                    + ", made from the menu photo.", 48, 640);
        } else if (item instanceof Drink && ((Drink) item).getMaxFlavors() > 0) {
            g.drawString("Pick a flavor and the photo changes to match it.", 48, 640);
        }
        if (!item.isOutOfStock()) {
            g.drawString(item.getStock() + " left today", 48, 662);
        }

        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString(fit(g, item.getName(), RIGHT - LEFT), LEFT, 136);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.RED);
        String price = FileHelper.money(buildLine(1).getUnitPrice());
        g.drawString(price, LEFT, 164);
        if (item.isLimitedEdition()) {
            g.setFont(Theme.SMALL_BOLD);
            g.setColor(Theme.TARO);
            g.drawString("Limited edition", LEFT + 80, 163);
        }
        g.setFont(Theme.LEAD);
        g.setColor(Theme.INK_SOFT);
        drawWrapped(g, item.getDescription(), LEFT, 200, RIGHT - LEFT, 27);

        // the fine print sits below everything you have to choose
        detailsY = quantityY + 108;
        g.setColor(Theme.LINE);
        g.drawLine(LEFT, detailsY, RIGHT, detailsY);
        g.setFont(Theme.BODY);
        g.setColor(Theme.MUTED);
        int bottom = drawWrapped(g, "Ingredients: " + item.getIngredients(), LEFT, detailsY + 30, RIGHT - LEFT, 22);
        bottom = drawWrapped(g, "Allergens: " + item.getAllergens(), LEFT, bottom + 6, RIGHT - LEFT, 22);
        setContentHeight(bottom + 30);

        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.INK_SOFT);
        if (item.hasChoice()) {
            g.drawString(item.getChoiceLabel().equals("Topping")
                    ? "Toppings: first one included, +" + FileHelper.money(MenuItem.EXTRA_TOPPING) + " each extra"
                    : item.getChoiceLabel(), LEFT, choiceLabelY);
        }
        if (item instanceof Drink) {
            Drink drink = (Drink) item;
            if (drink.getMaxFlavors() > 0) {
                g.drawString(drink.getMaxFlavors() == 2 ? "Pick 1 or 2 flavors" : "Pick a flavor", LEFT, flavorLabelY);
            } else {
                g.drawString("Flavor", LEFT, flavorLabelY);
                g.setFont(Theme.BODY);
                g.setColor(Theme.INK);
                g.drawString(drink.getFixedFlavor() + " (this drink comes one way)", LEFT + 60, flavorLabelY);
                g.setFont(Theme.SMALL_BOLD);
                g.setColor(Theme.INK_SOFT);
            }
            g.drawString("Toppings: first one included, +" + FileHelper.money(MenuItem.EXTRA_TOPPING) + " each extra", LEFT, toppingLabelY);
        }
        for (ChipButton chip : choiceChips) chip.draw(g);
        for (ChipButton chip : flavorChips) chip.draw(g);
        for (ChipButton chip : toppingChips) chip.draw(g);

        minusChip.draw(g);
        plusChip.draw(g);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(String.valueOf(quantity), LEFT + 54, quantityY + 32);
        addButton.setEnabled(!item.isOutOfStock());
        addButton.setLabel(item.isOutOfStock() ? "Out of stock"
                : "Add " + quantity + " for " + FileHelper.money(buildLine(quantity).getLineTotal()));
        addButton.draw(g);
        checkoutButton.setVisible(app.getCartCount() > 0);
        checkoutButton.draw(g);

        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(messageIsError ? Theme.TOMATO : Theme.MATCHA);
            g.drawString(message, LEFT, quantityY + 82);
        }
    }

    private void toggleFlavor(ChipButton chip) {
        Drink drink = (Drink) item;
        String flavor = chip.getLabel().split(" \\+")[0];
        if (chip.isSelected()) {
            chip.setSelected(false);
            pickedFlavors.remove(flavor);
            return;
        }
        if (drink.getMaxFlavors() == 1) {
            for (ChipButton other : flavorChips) other.setSelected(false);
            pickedFlavors.clear();
        } else if (pickedFlavors.size() >= drink.getMaxFlavors()) {
            message = "This drink takes up to " + drink.getMaxFlavors() + " flavors. Tap one to remove it first.";
            messageIsError = true;
            return;
        }
        chip.setSelected(true);
        pickedFlavors.add(flavor);
        message = "";
    }

    private void selectOnly(ArrayList<ChipButton> chips, ChipButton picked) {
        for (ChipButton chip : chips) chip.setSelected(chip == picked);
    }

    /** Any number of toppings can be on. "none" turns the others off, and comes back if all are off. */
    private void toggleTopping(ArrayList<ChipButton> chips, ChipButton picked, String none) {
        if (picked.getLabel().equals(none)) {
            selectOnly(chips, picked);
            return;
        }
        picked.setSelected(!picked.isSelected());
        boolean any = false;
        for (ChipButton chip : chips) {
            if (chip.getLabel().equals(none)) chip.setSelected(false);
            else if (chip.isSelected()) any = true;
        }
        for (ChipButton chip : chips) {
            if (chip.getLabel().equals(none)) chip.setSelected(!any);
        }
    }

    /** The cart line for what is picked right now, so the price shown is the price charged. */
    private CartItem buildLine(int count) {
        if (!(item instanceof Drink) && !item.hasChoice()) return new CartItem(item, count);
        String choice = item.hasChoice() ? item.getChoiceLabel() + ": " + selectedLabel(choiceChips) : "";
        String topping = item instanceof Drink ? selectedLabel(toppingChips) : "";
        return new CartItem(item, count, new ArrayList<String>(pickedFlavors), topping, choice);
    }

    /** Every selected chip's label, separated by commas. */
    private String selectedLabel(ArrayList<ChipButton> chips) {
        ArrayList<String> labels = new ArrayList<String>();
        for (ChipButton chip : chips) {
            if (chip.isSelected()) labels.add(chip.getLabel());
        }
        return String.join(", ", labels);
    }

    private void addToOrder() {
        if (item instanceof Drink && ((Drink) item).getMaxFlavors() > 0 && pickedFlavors.size() == 0) {
            message = "Pick at least one flavor first.";
            messageIsError = true;
            return;
        }
        int available = item.getStock() - app.quantityInCart(item.getName());
        if (quantity > available) {
            message = available <= 0 ? "Your order already has the last ones we have." : "Only " + available + " more available today.";
            messageIsError = true;
            return;
        }
        CartItem line = buildLine(quantity);
        app.getCart().add(line);
        message = "Added to your order.";
        messageIsError = false;
        quantity = 1;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        if (handleHeaderClick(x, e.getY())) return;
        int y = pageY(e);
        if (backLink.contains(x, y)) {
            app.show(BobaApp.MENU);
            return;
        }
        for (ChipButton chip : flavorChips) {
            if (chip.contains(x, y)) toggleFlavor(chip);
        }
        for (ChipButton chip : choiceChips) {
            if (!chip.contains(x, y)) continue;
            if (item.getChoiceLabel().equals("Topping")) {
                toggleTopping(choiceChips, chip, "Plain");
            } else {
                selectOnly(choiceChips, chip);
            }
        }
        for (ChipButton chip : toppingChips) {
            if (chip.contains(x, y)) toggleTopping(toppingChips, chip, "No topping");
        }
        if (minusChip.contains(x, y)) quantity = Math.max(1, quantity - 1);
        if (plusChip.contains(x, y)) quantity = Math.min(9, quantity + 1);
        if (addButton.contains(x, y)) {
            addToOrder();
        }
        if (checkoutButton.contains(x, y)) {
            app.order();
            return;
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        addButton.setPressed(addButton.contains(e.getX(), pageY(e)));
        checkoutButton.setPressed(checkoutButton.contains(e.getX(), pageY(e)));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        addButton.setPressed(false);
        checkoutButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    /** Escape goes back to the menu; + and - change the quantity. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) app.show(BobaApp.MENU);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        if (e.getKeyChar() == '+') quantity = Math.min(9, quantity + 1);
        if (e.getKeyChar() == '-') quantity = Math.max(1, quantity - 1);
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
