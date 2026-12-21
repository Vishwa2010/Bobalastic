import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

/** Paper-style receipt for the order that was just placed. */
public class ReceiptPanel extends CustomerPanel implements MouseListener, KeyListener {
    private BobaButton menuButton = new BobaButton("Back to menu", 700, 470, 220, 50);
    private BobaButton reviewButton = new BobaButton("Leave a review", 700, 534, 220, 50, Theme.INK, Theme.WHITE);

    public ReceiptPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() { }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.RECEIPT);
        Order order = app.getLastOrder();
        if (order == null) return;

        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Order in.", 700, 150);
        g.setFont(Theme.BODY);
        g.setColor(Theme.INK_SOFT);
        int y = drawWrapped(g, order.getWaitText() + ".", 700, 184, 300, 20);
        Store store = app.getStore();
        if (store != null) {
            y = drawWrapped(g, store.getTitle() + ", " + store.getStreet() + ", " + store.getCity() + ".",
                    700, y + 8, 300, 20);
            g.drawString("Questions? Call " + store.getPhone(), 700, y + 8);
        }
        menuButton.draw(g);
        reviewButton.draw(g);

        drawReceipt(g, order);
    }

    private void drawReceipt(Graphics2D g, Order order) {
        int x = 180;
        int w = 440;
        int top = 96;
        int lines = Math.min(order.getItems().size(), 6);
        int bottom = top + 360;
        for (int i = 0; i < lines; i++) {
            String options = order.getItems().get(i).getOptionText();
            bottom += Math.max(36, 20 + 16 * lineCount(getFontMetrics(Theme.SMALL), options, 320));
        }
        setContentHeight(bottom + 40);
        // paper with a torn, zigzag bottom edge
        Polygon paper = new Polygon();
        paper.addPoint(x, top);
        paper.addPoint(x + w, top);
        paper.addPoint(x + w, bottom);
        for (int zx = x + w; zx > x; zx -= 20) {
            paper.addPoint(zx - 10, bottom + 10);
            paper.addPoint(zx - 20, bottom);
        }
        g.setColor(Theme.LINE);
        g.translate(4, 5);
        g.fillPolygon(paper);
        g.translate(-4, -5);
        g.setColor(Theme.MIST);
        g.fillPolygon(paper);

        int cx = x + 28;
        int right = x + w - 28;
        int y = top + 40;
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString("Bobablastic", cx, y);
        g.setFont(Theme.SMALL);
        drawRight(g, "Order #" + order.getId(), right, y);
        y += 22;
        g.setColor(Theme.MUTED);
        g.drawString(order.getTimeText() + "  \u00b7  " + order.getUsername(), cx, y);
        y += 20;
        String where = order.getFulfillment().getType().equals("DELIVERY") ? order.getFulfillment().toString()
                : "Pickup at " + (app.getStore() == null ? "the truck" : app.getStore().getTitle());
        g.drawString(fit(g, where, w - 56), cx, y);
        y += 16;
        y = dashed(g, cx, right, y);

        for (int i = 0; i < lines; i++) {
            CartItem line = order.getItems().get(i);
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK);
            g.drawString(line.getQuantity() + "  " + fit(g, line.getItemName(), 260), cx, y);
            drawRight(g, FileHelper.money(line.getLineTotal()), right, y);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.MUTED);
            int after = drawWrapped(g, line.getOptionText(), cx + 20, y + 16, 320, 16);
            y = Math.max(y + 36, after + 4);
        }
        if (order.getItems().size() > lines) {
            g.drawString("+ " + (order.getItems().size() - lines) + " more lines", cx, y);
            y += 20;
        }
        y = dashed(g, cx, right, y);
        y = row(g, "Subtotal", order.getSubtotal(), cx, right, y);
        if (order.getDiscount() > 0) y = row(g, order.getRewardUsed() + " (reward)", -order.getDiscount(), cx, right, y);
        if (order.getDeliveryFee() > 0) y = row(g, "Delivery fee", order.getDeliveryFee(), cx, right, y);
        y = row(g, "Sales tax", order.getTax(), cx, right, y);
        y = row(g, "Tip", order.getTip(), cx, right, y);
        y = dashed(g, cx, right, y);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString("Total", cx, y + 6);
        drawRight(g, FileHelper.money(order.getTotal()), right, y + 6);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("Thanks for stopping by the truck.", cx, y + 36);
    }

    private int row(Graphics2D g, String label, double amount, int cx, int right, int y) {
        g.setFont(Theme.BODY);
        g.setColor(Theme.INK_SOFT);
        g.drawString(label, cx, y);
        drawRight(g, (amount < 0 ? "-" : "") + FileHelper.money(Math.abs(amount)), right, y);
        return y + 24;
    }

    private int dashed(Graphics2D g, int x1, int x2, int y) {
        g.setColor(Theme.MUTED);
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{3f, 4f}, 0f));
        g.drawLine(x1, y, x2, y);
        g.setStroke(new BasicStroke(1f));
        return y + 28;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (handleHeaderClick(e.getX(), e.getY())) return;
        if (menuButton.contains(e.getX(), e.getY())) app.show(BobaApp.MENU);
        else if (reviewButton.contains(e.getX(), e.getY())) app.show(BobaApp.REVIEWS);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        menuButton.setPressed(menuButton.contains(e.getX(), e.getY()));
        reviewButton.setPressed(reviewButton.contains(e.getX(), e.getY()));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        menuButton.setPressed(false);
        reviewButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) app.show(BobaApp.MENU);
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
