import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;

/** Business side: stock counts, limited-edition flags, removing items and adding new ones. */
public class MenuEditorPanel extends BusinessPanel implements MouseListener, KeyListener {
    private static final int PER_PAGE = 11;
    private ArrayList<Rectangle> rowBoxes = new ArrayList<Rectangle>();
    private MenuItem selected;
    private int page;
    private boolean confirmRemove;
    private String message = "";
    private boolean messageIsError;

    private ChipButton minusChip = new ChipButton("- 1", 560, 190, 50, Theme.INK);
    private ChipButton plusChip = new ChipButton("+ 1", 680, 190, 50, Theme.INK);
    private TextBox stockBox = new TextBox("Exact count", 760, 186, 120, 36, 4);
    private ChipButton setChip = new ChipButton("Set stock", 890, 190, 90, Theme.RED);
    private ChipButton limitedChip = new ChipButton("Limited edition", 560, 244, 130, Theme.TARO);
    private BobaButton removeButton = new BobaButton("Remove from menu", 860, 238, 200, 42, Theme.TOMATO, Theme.WHITE);
    private LinkButton pageLink = new LinkButton("Next page", 30, 676, Theme.RED);

    private TextBox nameBox = new TextBox("Item name", 560, 384, 300, 36, 30);
    private TextBox priceBox = new TextBox("Price", 872, 384, 90, 36, 6);
    private TextBox newStockBox = new TextBox("Stock", 974, 384, 86, 36, 4);
    private TextBox descriptionBox = new TextBox("Short description", 560, 432, 500, 36, 120);
    private ArrayList<ChipButton> sectionChips = new ArrayList<ChipButton>();
    private BobaButton addButton = new BobaButton("Add to menu", 560, 614, 180, 46);
    private TextBox[] boxes = {stockBox, nameBox, priceBox, newStockBox, descriptionBox};

    public MenuEditorPanel(BobaApp app) {
        super(app);
        stockBox.setNumbersOnly(true);
        priceBox.setNumbersOnly(true);
        newStockBox.setNumbersOnly(true);
        int x = 560;
        int y = 490;
        for (String section : MenuManager.SECTIONS) {
            int w = section.length() * 7 + 24;
            if (x + w > 1060) {
                x = 560;
                y += 38;
            }
            sectionChips.add(new ChipButton(section, x, y, w, Theme.MATCHA));
            x += w + 8;
        }
        sectionChips.get(0).setSelected(true);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        if (selected == null || !app.getMenu().getItems().contains(selected)) {
            selected = app.getMenu().getItems().size() > 0 ? app.getMenu().getItems().get(0) : null;
        }
        MenuItem fromAlert = app.takeItemToEdit();     // sent here by a low-stock alert
        if (fromAlert != null && app.getMenu().getItems().contains(fromAlert)) {
            selected = fromAlert;
            page = app.getMenu().getItems().indexOf(fromAlert) / PER_PAGE;
            stockBox.clear();
        }
        message = "";
        confirmRemove = false;
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_MENU);
        ArrayList<MenuItem> items = app.getMenu().getItems();
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Menu & stock", 30, 116);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(items.size() + " items  \u00b7  click one to edit it", 30, 138);

        rowBoxes.clear();
        // removing the last item on a page steps back to the page before
        page = Math.max(0, Math.min(page, (items.size() - 1) / PER_PAGE));
        int y = 156;
        int start = page * PER_PAGE;
        for (int i = start; i < items.size() && i < start + PER_PAGE; i++) {
            MenuItem item = items.get(i);
            if (item == selected) {
                g.setColor(Theme.MIST);
                g.fillRect(20, y, 500, 44);
                g.setColor(Theme.RED);
                g.fillRect(20, y, 5, 44);
            }
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.INK);
            g.drawString(fit(g, item.getName(), 210), 36, y + 20);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.MUTED);
            g.drawString(item.getSubcategory() + "  \u00b7  " + FileHelper.money(item.getPrice()), 36, y + 37);
            if (item.isLimitedEdition()) {
                g.setFont(Theme.SMALL_BOLD);
                g.setColor(Theme.TARO);
                g.drawString("LIMITED", 300, y + 28);
            }
            g.setFont(Theme.BODY_BOLD);
            g.setColor(item.isOutOfStock() ? Theme.TOMATO : item.getStock() < 5 ? Theme.RED : Theme.INK);
            drawRight(g, item.isOutOfStock() ? "OUT" : item.getStock() + " left", 508, y + 28);
            rowBoxes.add(new Rectangle(20, y, 500, 44));
            y += 46;
        }
        pageLink.setVisible(items.size() > PER_PAGE);
        pageLink.setLabel(start + PER_PAGE < items.size() ? "Next page" : "First page");
        pageLink.draw(g);

        drawEditor(g);
        drawAddForm(g);
    }

    private void drawEditor(Graphics2D g) {
        if (selected == null) return;
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString(selected.getName(), 560, 116);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(selected.getCategory() + " / " + selected.getSubcategory() + "  \u00b7  "
                + FileHelper.money(selected.getPrice()), 560, 138);
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.INK_SOFT);
        g.drawString("STOCK ON HAND", 560, 178);
        minusChip.draw(g);
        plusChip.draw(g);
        g.setFont(Theme.HEADING);
        g.setColor(selected.isOutOfStock() ? Theme.TOMATO : Theme.INK);
        String count = String.valueOf(selected.getStock());
        g.drawString(count, 645 - g.getFontMetrics().stringWidth(count) / 2 + 2, 212);
        stockBox.draw(g);
        setChip.draw(g);
        limitedChip.setSelected(selected.isLimitedEdition());
        limitedChip.setLabel(selected.isLimitedEdition() ? "Limited edition: on" : "Limited edition: off");
        limitedChip.draw(g);
        removeButton.setLabel(confirmRemove ? "Click again to remove" : "Remove from menu");
        removeButton.draw(g);
        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(messageIsError ? Theme.TOMATO : Theme.MATCHA);
            g.drawString(message, 560, 312);
        }
    }

    private void drawAddForm(Graphics2D g) {
        g.setColor(Theme.LINE);
        g.drawLine(560, 330, 1060, 330);
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString("Add a new item", 560, 364);
        nameBox.draw(g);
        priceBox.draw(g);
        newStockBox.draw(g);
        descriptionBox.draw(g);
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.INK_SOFT);
        g.drawString("SECTION", 560, 484);
        for (ChipButton chip : sectionChips) chip.draw(g);
        addButton.draw(g);
    }

    private void setStock(int value) {
        selected.setStock(value);
        app.getMenu().saveStock();
        message = selected.getName() + " stock saved: " + selected.getStock();
        messageIsError = false;
    }

    private void addItem() {
        String name = FileHelper.clean(nameBox.getText()).replace(",", "");
        double price;
        int stock;
        try {
            price = Double.parseDouble(priceBox.getText());
            stock = newStockBox.getText().length() == 0 ? 20 : Integer.parseInt(newStockBox.getText());
        } catch (NumberFormatException e) {
            message = "Price and stock need to be numbers.";
            messageIsError = true;
            return;
        }
        if (name.length() < 2) {
            message = "Give the new item a name.";
            messageIsError = true;
            return;
        }
        if (app.getMenu().nameTaken(name)) {
            message = "There's already an item called " + name + ".";
            messageIsError = true;
            return;
        }
        String section = MenuManager.SECTIONS[0];
        for (ChipButton chip : sectionChips) {
            if (chip.isSelected()) section = chip.getLabel();
        }
        String category = MenuManager.categoryFor(section);
        String description = FileHelper.clean(descriptionBox.getText());
        if (description.length() == 0) description = "Ask at the window for details.";
        MenuItem item = category.equals("Drinks") ? new Drink(name, section, price, description)
                : new FoodItem(name, category, section, price, description);
        item.setStock(stock);
        app.getMenu().add(item);
        app.getMenu().saveMenu();
        app.getMenu().saveStock();
        selected = item;
        page = (app.getMenu().getItems().size() - 1) / PER_PAGE;
        nameBox.clear();
        priceBox.clear();
        newStockBox.clear();
        descriptionBox.clear();
        message = name + " added to " + section + ".";
        messageIsError = false;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        int y = e.getY();
        if (handleHeaderClick(x, y)) return;
        for (TextBox box : boxes) {
            box.setFocused(box.contains(x, y));
        }
        for (int i = 0; i < rowBoxes.size(); i++) {
            if (rowBoxes.get(i).contains(x, y)) {
                selected = app.getMenu().getItems().get(page * PER_PAGE + i);
                confirmRemove = false;
                message = "";
                stockBox.clear();
            }
        }
        if (pageLink.contains(x, y)) {
            page = (page + 1) * PER_PAGE < app.getMenu().getItems().size() ? page + 1 : 0;
        }
        if (selected != null) {
            if (minusChip.contains(x, y)) setStock(selected.getStock() - 1);
            if (plusChip.contains(x, y)) setStock(selected.getStock() + 1);
            if (setChip.contains(x, y)) {
                try {
                    setStock(Integer.parseInt(stockBox.getText()));
                    stockBox.clear();
                } catch (NumberFormatException ex) {
                    message = "Type a whole number in the box first.";
                    messageIsError = true;
                }
            }
            if (limitedChip.contains(x, y)) {
                selected.setLimitedEdition(!selected.isLimitedEdition());
                app.getMenu().saveMenu();
                message = selected.isLimitedEdition() ? "Marked as limited edition." : "No longer limited edition.";
                messageIsError = false;
            }
            if (removeButton.contains(x, y)) {
                if (confirmRemove) {
                    String name = selected.getName();
                    app.getMenu().remove(selected);
                    app.getMenu().saveMenu();
                    app.getMenu().saveStock();
                    selected = null;
                    onShow();
                    message = name + " removed from the menu.";
                    messageIsError = false;
                } else {
                    confirmRemove = true;
                }
            } else {
                confirmRemove = false;
            }
        }
        for (ChipButton chip : sectionChips) {
            if (chip.contains(x, y)) {
                for (ChipButton other : sectionChips) other.setSelected(other == chip);
            }
        }
        if (addButton.contains(x, y)) addItem();
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        addButton.setPressed(addButton.contains(e.getX(), e.getY()));
        removeButton.setPressed(removeButton.contains(e.getX(), e.getY()));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        addButton.setPressed(false);
        removeButton.setPressed(false);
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

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_TAB) {
            int focused = -1;
            for (int i = 0; i < boxes.length; i++) {
                if (boxes[i].isFocused()) focused = i;
            }
            for (TextBox box : boxes) box.setFocused(false);
            boxes[(focused + 1) % boxes.length].setFocused(true);
        } else {
            for (TextBox box : boxes) box.keyPressed(e);
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
