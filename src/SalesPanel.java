import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.HashMap;

/** Business side: numbers worked out from Data/orders.txt. */
public class SalesPanel extends BusinessPanel implements MouseListener, KeyListener {

    public SalesPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        app.getAnalytics().setStore(app.getStaffStore());
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_SALES);
        SalesAnalytics a = app.getAnalytics();

        // one big number, then smaller ones beside it
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.MUTED);
        g.drawString("TOTAL REVENUE (THIS LOCATION, WITH TAX AND TIPS)", 30, 112);
        g.setFont(Theme.DISPLAY);
        g.setColor(Theme.INK);
        g.drawString(FileHelper.money(a.getTotalRevenue()), 26, 176);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.INK_SOFT);
        g.drawString("Food and drink sales after rewards: " + FileHelper.money(a.getTotalSales())
                + "   \u00b7   Tips: " + FileHelper.money(a.getTipTotal()), 30, 202);

        stat(g, "ORDERS", String.valueOf(a.getOrderCount()), 520, 112);
        stat(g, "AVERAGE ORDER", FileHelper.money(a.getAverageOrder()), 690, 112);
        stat(g, "OPEN NOW", String.valueOf(app.getOrders().getActiveCount(app.getStaffStore())), 900, 112);

        drawSplit(g, a, 520, 186);

        g.setColor(Theme.LINE);
        g.drawLine(30, 236, 1070, 236);

        drawBars(g, "Most popular items, by units sold", a.getUnitsByItem(), 30, 276, 460, 8, Theme.RED);
        drawBars(g, "Top flavors", a.getFlavorCounts(), 550, 276, 220, 8, Theme.TARO);
        drawBars(g, "Top toppings", a.getToppingCounts(), 830, 276, 240, 5, Theme.MATCHA);
    }

    private void stat(Graphics2D g, String label, String value, int x, int y) {
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.MUTED);
        g.drawString(label, x, y);
        g.setFont(Theme.TITLE);
        g.setColor(Theme.INK);
        g.drawString(value, x, y + 34);
    }

    /** Pickup vs delivery as one split bar. */
    private void drawSplit(Graphics2D g, SalesAnalytics a, int x, int y) {
        int total = a.getPickupCount() + a.getDeliveryCount();
        int w = 540;
        int pickupWidth = total == 0 ? w / 2 : w * a.getPickupCount() / total;
        g.setColor(Theme.MATCHA);
        g.fillRect(x, y, pickupWidth, 16);
        g.setColor(Theme.TARO);
        g.fillRect(x + pickupWidth, y, w - pickupWidth, 16);
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.MATCHA);
        g.drawString("Pickup " + a.getPickupCount(), x, y + 34);
        g.setColor(Theme.TARO);
        drawRight(g, "Delivery " + a.getDeliveryCount(), x + w, y + 34);
    }

    private void drawBars(Graphics2D g, String title, HashMap<String, Integer> counts, int x, int y, int width,
                          int limit, Color color) {
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(title, x, y);
        ArrayList<String> top = SalesAnalytics.ranked(counts, limit);
        if (top.size() == 0) {
            g.setFont(Theme.SMALL);
            g.setColor(Theme.MUTED);
            g.drawString("No orders yet.", x, y + 30);
            return;
        }
        int most = counts.get(top.get(0));
        int barY = y + 26;
        for (int i = 0; i < top.size(); i++) {
            String name = top.get(i);
            int value = counts.get(name);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.INK_SOFT);
            g.drawString(fit(g, (i + 1) + ".  " + name, width - 40), x, barY + 12);
            drawRight(g, String.valueOf(value), x + width, barY + 12);
            g.setColor(Theme.MIST_DARK);
            g.fillRect(x, barY + 20, width, 10);
            // the leader gets the full color, the rest a softer version of it
            g.setColor(i == 0 ? color : new Color(color.getRed(), color.getGreen(), color.getBlue(), 130));
            g.fillRect(x, barY + 20, Math.max(4, width * value / most), 10);
            barY += 46;
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        handleHeaderClick(e.getX(), e.getY());
    }

    @Override
    public void mousePressed(MouseEvent e) { }

    @Override
    public void mouseReleased(MouseEvent e) { }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    /** R reloads the numbers from orders.txt. */
    @Override
    public void keyTyped(KeyEvent e) {
        if (e.getKeyChar() == 'r' || e.getKeyChar() == 'R') {
            app.getAnalytics().recalculate();
            repaint();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
