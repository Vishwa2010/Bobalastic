import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

/** Menu browsing: section tabs across the top and a grid of large photos with name and price. */
public class MenuPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final int CARD = 314;
    private LinkButton storeLink = new LinkButton("Find your store", 0, 152, Theme.WHITE);
    private double lineX = -1;
    private double lineWidth;
    private long lineAt;
    private ChipButton[] tabs = new ChipButton[MenuManager.SECTIONS.length];
    private String section = MenuManager.SECTIONS[0];

    // clickable areas rebuilt every time the menu is drawn
    private ArrayList<Rectangle> hitBoxes = new ArrayList<Rectangle>();
    private ArrayList<MenuItem> hitItems = new ArrayList<MenuItem>();

    public MenuPanel(BobaApp app) {
        super(app);
        FontMetrics fm = getFontMetrics(Theme.SMALL_BOLD);
        int x = 48;
        int y = 210;
        for (int i = 0; i < tabs.length; i++) {
            int w = fm.stringWidth(MenuManager.SECTIONS[i]) + 30;
            if (x + w > 1052) {
                x = 48;
                y += 40;
            }
            tabs[i] = new ChipButton(MenuManager.SECTIONS[i], x, y, w);
            x += w + 8;
        }
        storeLink.setHoverColor(Theme.WHITE);
        storeLink.setLineColor(Theme.WHITE);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        lineX = -1;
    }

    private int gridTop() {
        return tabs[tabs.length - 1].getBounds().y + 70;
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.MENU);
        ArrayList<MenuItem> items = new ArrayList<MenuItem>();
        for (MenuItem item : app.getMenu().getSection(section)) {
            if (app.getStores().sells(app.getStore(), item.getName())) items.add(item);
        }
        drawBanner(g, items.size());

        hitBoxes.clear();
        hitItems.clear();
        int top = gridTop();
        setContentHeight(top + (items.size() + 2) / 3 * 402 + 20);
        if (items.size() == 0) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            g.drawString("Nothing in this section right now. Check back soon.", 48, top + 30);
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            // cards rise in one after another as they come into view
            int y = top + (i / 3) * 402;
            double shown = reveal(section + i, y - getScroll() < getHeight() - 60, (i % 3) * 0.08);
            Graphics2D card = appear(g, shown, 50);
            drawCard(card, items.get(i), 48 + (i % 3) * (CARD + 31), y);
            card.dispose();
        }
    }

    /** The section name on a red band that runs on from the top bar, with the tabs along the bottom. */
    private void drawBanner(Graphics2D g, int count) {
        g.setColor(Theme.RED);
        g.fillRect(0, 0, getWidth(), 250);
        Graphics2D words = appear(g, reveal("title" + section, true, 0), 24);
        words.setColor(Theme.WHITE);
        words.setFont(Theme.DISPLAY);
        words.drawString(section, 48, 148);
        words.setFont(Theme.BODY);
        words.drawString(count + (count == 1 ? " item" : " items"), 50, 176);
        words.dispose();

        // which location this menu is for
        Store store = app.getStore();
        storeLink.setLabel(store == null ? "Find your store" : "Change store");
        g.setFont(Theme.BODY_BOLD);
        int linkWidth = g.getFontMetrics().stringWidth(storeLink.getLabel());
        if (store != null) {
            StoreBanner.draw(g, store, app.getStores().getAll(), 692, 86, 360);
            g.setColor(Theme.WHITE);
            g.setFont(Theme.SMALL);
            drawRight(g, "Items and prices may vary", 676, 132);
        }
        storeLink.moveTo(store == null ? 1048 - linkWidth : 672 - linkWidth, store == null ? 126 : 142);
        storeLink.draw(g);

        Rectangle picked = null;
        for (ChipButton tab : tabs) {
            tab.setSelected(tab.getLabel().equals(section));
            tab.setBanner(Theme.RED);
            tab.draw(g);
            if (tab.isSelected()) picked = tab.getBounds();
        }
        // one white line slides under the chosen tab
        if (lineX < 0) {
            lineX = picked.x;
            lineWidth = picked.width;
        }
        long now = System.nanoTime();
        double step = 1 - Math.exp(-Math.min(0.016, (now - lineAt) / 1e9) * 16);
        lineAt = now;
        lineX += (picked.x - lineX) * step;
        lineWidth += (picked.width - lineWidth) * step;
        if (Math.abs(picked.x - lineX) > 0.5 || Math.abs(picked.width - lineWidth) > 0.5) keepMoving();
        g.setColor(Theme.WHITE);
        g.fill(new RoundRectangle2D.Double(lineX + 8, 246, lineWidth - 16, 4, 4, 4));
    }

    private void drawCard(Graphics2D g, MenuItem item, int x, int y) {
        if (y - getScroll() > getHeight() || y + 402 - getScroll() < 0) return;   // off screen
        Rectangle box = new Rectangle(x, y, CARD, 382);
        boolean over = isHover(box);
        if (over) BobaButton.markPointerOver();
        double up = lift(item.getName(), over);
        int lifted = y - (int) Math.round(up * 8);
        g.setColor(Theme.MIST);
        g.fillRoundRect(x, lifted, CARD, 310, Theme.CORNER, Theme.CORNER);

        BufferedImage picture = ImageStore.forItem(item);
        int grow = (int) Math.round(up * 14);
        Graphics2D photo = (Graphics2D) g.create();   // zooms toward you inside its frame
        photo.clipRect(x + 8, lifted + 8, CARD - 16, 294);
        if (ImageStore.isCutOut(picture)) {
            ImageStore.drawFit(photo, picture, x + 20 - grow, lifted + 18 - grow, CARD - 40 + grow * 2, 278 + grow * 2);
        } else {
            ImageStore.drawCover(photo, picture, x + 8 - grow, lifted + 8 - grow, CARD - 16 + grow * 2, 294 + grow * 2);
        }
        photo.dispose();
        if (item.isOutOfStock()) {
            drawBadge(g, "Out of stock", x + 16, lifted + 16, Theme.TOMATO);
        } else if (item.isLimitedEdition()) {
            drawBadge(g, "Limited edition", x + 16, lifted + 16, Theme.INK);
        }

        g.setFont(Theme.HEADING);
        g.setColor(over ? Theme.RED : Theme.INK);
        g.drawString(fit(g, item.getName(), CARD - 4), x + 2, y + 344);
        g.setFont(Theme.BODY);
        g.setColor(Theme.MUTED);
        g.drawString(FileHelper.money(item.getPrice()), x + 2, y + 370);
        hitBoxes.add(box);
        hitItems.add(item);
    }

    private static void drawBadge(Graphics2D g, String text, int x, int y, Color color) {
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(color);
        g.fillRoundRect(x, y, g.getFontMetrics().stringWidth(text) + 24, 28, 28, 28);
        g.setColor(Theme.WHITE);
        g.drawString(text, x + 12, y + 19);
    }

    /** Red band across a photo when the item can't be ordered. */
    public static void drawOutOfStock(Graphics2D g, int x, int y, int w) {
        g.setColor(Theme.TOMATO);
        g.fillRect(x, y, w, 42);
        g.setColor(Theme.WHITE);
        g.setFont(Theme.BODY_BOLD);
        g.drawString("Out of stock for now. Back after the next restock.", x + 14, y + 26);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        if (handleHeaderClick(x, e.getY())) return;
        int y = pageY(e);
        if (storeLink.contains(x, y)) {
            app.show(BobaApp.STORES);
            return;
        }
        for (ChipButton tab : tabs) {
            if (tab.contains(x, y)) {
                pick(tab.getLabel());
                return;
            }
        }
        for (int i = 0; i < hitBoxes.size(); i++) {
            if (hitBoxes.get(i).contains(x, y)) {
                Rectangle card = hitBoxes.get(i);
                app.openItem(hitItems.get(i), new Rectangle(card.x + 8, card.y - getScroll(), CARD - 16, 294));
                return;
            }
        }
    }

    private void pick(String name) {
        section = name;
        resetScroll();
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) { }

    @Override
    public void mouseReleased(MouseEvent e) { }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    /** Left and right arrows change section; up and down scroll. */
    @Override
    public void keyPressed(KeyEvent e) {
        int index = 0;
        for (int i = 0; i < MenuManager.SECTIONS.length; i++) {
            if (MenuManager.SECTIONS[i].equals(section)) index = i;
        }
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) pick(MenuManager.SECTIONS[Math.min(index + 1, tabs.length - 1)]);
        if (e.getKeyCode() == KeyEvent.VK_LEFT) pick(MenuManager.SECTIONS[Math.max(index - 1, 0)]);
        if (e.getKeyCode() == KeyEvent.VK_DOWN) scrollBy(200);
        if (e.getKeyCode() == KeyEvent.VK_UP) scrollBy(-200);
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
