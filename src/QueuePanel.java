import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;

/** Business side: open orders from the PriorityQueue, most important at the top. */
public class QueuePanel extends BusinessPanel implements MouseListener, KeyListener {
    private static final int PER_PAGE = 8;
    private ArrayList<Order> queue = new ArrayList<Order>();
    private ArrayList<Rectangle> rowBoxes = new ArrayList<Rectangle>();
    private LinkButton copyLink = new LinkButton("Copy number", 0, 0, Theme.INK);
    private String copied = "";
    private Order selected;
    private int page;
    private BobaButton readyButton = new BobaButton("Mark ready", 610, 630, 190, 48);
    private BobaButton completeButton = new BobaButton("Complete and remove", 816, 630, 240, 48, Theme.INK, Theme.WHITE);
    private LinkButton pageLink = new LinkButton("Next page", 30, 676, Theme.RED);

    public QueuePanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        refresh();
        page = 0;
    }

    private void refresh() {
        queue = app.getOrders().getQueueInOrder();
        if (selected == null || !queue.contains(selected)) {
            selected = queue.size() > 0 ? queue.get(0) : null;
        }
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_QUEUE);
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Order queue", 30, 116);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("Oldest first, with big tickets and quick small orders moved up a few minutes.", 30, 138);

        rowBoxes.clear();
        if (queue.size() == 0) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            g.drawString("No open orders. New ones show up here as soon as they're placed.", 30, 180);
            return;
        }
        int y = 160;
        int start = page * PER_PAGE;
        for (int i = start; i < queue.size() && i < start + PER_PAGE; i++) {
            drawRow(g, queue.get(i), i + 1, y);
            rowBoxes.add(new Rectangle(20, y, 540, 58));
            y += 62;
        }
        pageLink.setVisible(queue.size() > PER_PAGE);
        pageLink.setLabel(start + PER_PAGE < queue.size() ? "Next page" : "First page");
        pageLink.draw(g);

        if (selected != null) drawDetail(g, selected);
    }

    private void drawRow(Graphics2D g, Order order, int rank, int y) {
        if (order == selected) {
            g.setColor(Theme.MIST);
            g.fillRect(20, y, 540, 58);
            g.setColor(Theme.RED);
            g.fillRect(20, y, 5, 58);
        }
        g.setFont(Theme.HEADING);
        g.setColor(rank == 1 ? Theme.RED : Theme.MUTED);
        g.drawString(String.valueOf(rank), 38, y + 36);
        g.setFont(Theme.BODY_BOLD);
        g.setColor(Theme.INK);
        g.drawString("#" + order.getId() + "  " + order.getUsername(), 80, y + 24);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.INK_SOFT);
        g.drawString(order.getItemCount() + (order.getItemCount() == 1 ? " item" : " items") + "  \u00b7  " + FileHelper.money(order.getTotal()) + "  \u00b7  "
                + order.getTimeText(), 80, y + 44);
        boolean delivery = order.getFulfillment().getType().equals("DELIVERY");
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(delivery ? Theme.TARO : Theme.MATCHA);
        drawRight(g, delivery ? "DELIVERY" : "PICKUP", 548, y + 24);
        if (order.getStatus().equals("READY")) {
            g.setColor(Theme.RED);
            drawRight(g, "READY", 548, y + 44);
        }
        g.setColor(Theme.LINE);
        g.drawLine(30, y + 59, 560, y + 59);
    }

    private void drawDetail(Graphics2D g, Order order) {
        int x = 610;
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString("Order #" + order.getId(), x, 116);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("for " + order.getUsername() + "  \u00b7  placed " + order.getTimeText(), x, 138);
        if (order.getPhone().length() > 0) {
            g.drawString("Store #" + order.getStoreNumber() + "  \u00b7  " + order.getPhone(), x, 156);
            g.drawString(fit(g, order.getDetails(), 450), x, 174);
            copyLink.setLabel(order.getPhone().equals(copied) ? "Copied" : "Copy number");
            copyLink.moveTo(x + 356, 137);
            copyLink.draw(g);
        }

        int top = order.getPhone().length() > 0 ? 186 : 156;
        boolean delivery = order.getFulfillment().getType().equals("DELIVERY");
        g.setColor(delivery ? Theme.TARO : Theme.MATCHA);
        g.fillRect(x, top, 450, delivery ? 62 : 40);
        g.setColor(Theme.WHITE);
        g.setFont(Theme.BODY_BOLD);
        g.drawString(delivery ? "Delivery  \u00b7  " + order.getWaitText().toLowerCase()
                : "Pickup at the window", x + 14, top + 26);
        if (delivery) {
            g.setFont(Theme.SMALL);
            g.drawString(fit(g, order.getFulfillment().getAddress(), 420), x + 14, top + 48);
        }

        int y = top + (delivery ? 96 : 74);
        int shown = 0;
        for (CartItem line : order.getItems()) {
            g.setFont(Theme.SMALL);
            int height = 23 + 17 * lineCount(g.getFontMetrics(), line.getOptionText(), 420);
            if (y + height > 560) {
                g.setFont(Theme.SMALL);
                g.drawString("+ " + (order.getItems().size() - shown) + " more lines", x, y);
                y += 22;
                break;
            }
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.INK);
            g.drawString(line.getQuantity() + " \u00d7 " + line.getItemName(), x, y);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.INK_SOFT);
            drawWrapped(g, line.getOptionText(), x + 22, y + 17, 420, 17);
            y += height;
            shown++;
        }
        y += 4;
        g.setFont(Theme.SMALL);
        g.setColor(Theme.INK_SOFT);
        String money = "Subtotal " + FileHelper.money(order.getSubtotal());
        if (order.getDiscount() > 0) money += "   Reward -" + FileHelper.money(order.getDiscount());
        if (order.getDeliveryFee() > 0) money += "   Delivery " + FileHelper.money(order.getDeliveryFee());
        g.drawString(money, x, y);
        g.drawString("Tax " + FileHelper.money(order.getTax()) + "   Tip " + FileHelper.money(order.getTip()), x, y + 18);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString("Total " + FileHelper.money(order.getTotal()), x, y + 48);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(String.format("Moved up %.1f minutes in the queue for its total and size.", order.getPriorityBoost()), x, y + 70);

        readyButton.setEnabled(order.getStatus().equals("ACTIVE"));
        readyButton.setLabel(order.getStatus().equals("READY") ? "Marked ready" : "Mark ready");
        readyButton.draw(g);
        completeButton.draw(g);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        int y = e.getY();
        if (handleHeaderClick(x, y)) return;
        for (int i = 0; i < rowBoxes.size(); i++) {
            if (rowBoxes.get(i).contains(x, y)) selected = queue.get(page * PER_PAGE + i);
        }
        if (selected != null && selected.getPhone().length() > 0 && copyLink.contains(x, y)) {
            copied = selected.getPhone();
            copy(copied);
        }
        if (pageLink.contains(x, y)) {
            page = (page + 1) * PER_PAGE < queue.size() ? page + 1 : 0;
        }
        if (selected != null && readyButton.contains(x, y)) {
            app.getOrders().markReady(selected);
        }
        if (selected != null && completeButton.contains(x, y)) {
            app.getOrders().complete(selected);
            selected = null;
            refresh();
            if (page * PER_PAGE >= queue.size()) page = 0;
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        readyButton.setPressed(readyButton.contains(e.getX(), e.getY()));
        completeButton.setPressed(completeButton.contains(e.getX(), e.getY()));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        readyButton.setPressed(false);
        completeButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    /** Up and down arrows move through the queue. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (queue.size() == 0) return;
        int index = Math.max(0, queue.indexOf(selected));
        if (e.getKeyCode() == KeyEvent.VK_DOWN) index = Math.min(queue.size() - 1, index + 1);
        if (e.getKeyCode() == KeyEvent.VK_UP) index = Math.max(0, index - 1);
        selected = queue.get(index);
        page = index / PER_PAGE;
        repaint();
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
