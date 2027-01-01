import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

/**
 * Business side: what needs attention first. Both lists come out of a PriorityQueue
 * (MenuManager.getLowStock and ReviewManager.getNeedingReply), so the most urgent is always on top.
 * Clicking a row opens the menu editor or the review desk on exactly that item or review.
 */
public class AlertsPanel extends BusinessPanel implements MouseListener {
    private static final int PER_PAGE = 7;
    private static final int ROW = 58;
    private static final int TOP = 232;
    private static final int LEFT_X = 30;
    private static final int RIGHT_X = 570;
    private static final int WIDTH = 500;

    private ArrayList<StockAlert> stock = new ArrayList<StockAlert>();
    private ArrayList<ReplyAlert> replies = new ArrayList<ReplyAlert>();
    private ArrayList<Rectangle> stockBoxes = new ArrayList<Rectangle>();
    private ArrayList<Rectangle> replyBoxes = new ArrayList<Rectangle>();
    private int stockPage;
    private int replyPage;
    private SimpleDateFormat dayFormat = new SimpleDateFormat("MMM d");
    private LinkButton stockMore = new LinkButton("More low stock", LEFT_X, 650, Theme.RED);
    private LinkButton replyMore = new LinkButton("More reviews", RIGHT_X, 650, Theme.RED);

    public AlertsPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
    }

    @Override
    public void onShow() {
        stock = app.getLowStockAlerts();
        replies = app.getReplyAlerts();
        stockPage = 0;
        replyPage = 0;
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_ALERTS);
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Alerts", 30, 116);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("The most urgent is always first. Click one to deal with it.", 30, 138);

        drawColumnTitle(g, LEFT_X, "Low stock", stock.size() + (stock.size() == 1 ? " item" : " items"),
                MenuManager.LOW_STOCK + " or fewer left, fewest first");
        drawColumnTitle(g, RIGHT_X, "Needs a reply", replies.size() + " waiting",
                "Lowest stars first, then the one that has waited longest");

        stockBoxes.clear();
        replyBoxes.clear();
        if (stock.size() == 0) {
            drawEmpty(g, LEFT_X, "Nothing is running low.");
        }
        int start = stockPage * PER_PAGE;
        for (int i = start; i < stock.size() && i < start + PER_PAGE; i++) {
            Rectangle box = new Rectangle(LEFT_X, TOP + (i - start) * ROW, WIDTH, ROW - 4);
            stockBoxes.add(box);
            drawStockRow(g, stock.get(i), box);
        }
        if (replies.size() == 0) {
            drawEmpty(g, RIGHT_X, "Every review has a reply.");
        }
        start = replyPage * PER_PAGE;
        for (int i = start; i < replies.size() && i < start + PER_PAGE; i++) {
            Rectangle box = new Rectangle(RIGHT_X, TOP + (i - start) * ROW, WIDTH, ROW - 4);
            replyBoxes.add(box);
            drawReplyRow(g, replies.get(i).getReview(), box);
        }

        stockMore.setVisible(stock.size() > PER_PAGE);
        stockMore.setLabel((stockPage + 1) * PER_PAGE < stock.size() ? "More low stock" : "Back to the first");
        stockMore.draw(g);
        replyMore.setVisible(replies.size() > PER_PAGE);
        replyMore.setLabel((replyPage + 1) * PER_PAGE < replies.size() ? "More reviews" : "Back to the first");
        replyMore.draw(g);
    }

    private void drawColumnTitle(Graphics2D g, int x, String title, String count, String note) {
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(title, x, 186);
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.RED);
        drawRight(g, count, x + WIDTH, 186);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(note, x, 208);
        g.setColor(Theme.LINE);
        g.drawLine(x, 218, x + WIDTH, 218);
    }

    private void drawEmpty(Graphics2D g, int x, String text) {
        g.setFont(Theme.BODY);
        g.setColor(Theme.INK_SOFT);
        g.drawString(text, x, TOP + 28);
    }

    private void hoverShade(Graphics2D g, Rectangle box) {
        if (isHover(box)) {
            BobaButton.markPointerOver();          // shows the hand cursor
            g.setColor(Theme.MIST);
            g.fillRect(box.x, box.y, box.width, box.height);
        }
    }

    private void drawStockRow(Graphics2D g, StockAlert alert, Rectangle box) {
        hoverShade(g, box);
        boolean soldOut = alert.getStock() == 0;
        g.setColor(soldOut ? Theme.TOMATO : Theme.GOLD);
        g.fillRect(box.x, box.y, 5, box.height);
        g.setFont(Theme.BODY_BOLD);
        g.setColor(Theme.INK);
        g.drawString(fit(g, alert.getItem().getName(), 330), box.x + 20, box.y + 25);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.INK_SOFT);
        g.drawString(alert.getItem().getCategory() + " / " + alert.getItem().getSubcategory(), box.x + 20, box.y + 45);
        g.setFont(Theme.HEADING);
        g.setColor(soldOut ? Theme.TOMATO : Theme.INK);
        drawRight(g, soldOut ? "Sold out" : alert.getStock() + " left", box.x + box.width - 12, box.y + 27);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        drawRight(g, "Set stock", box.x + box.width - 12, box.y + 45);
        g.setColor(Theme.LINE);
        g.drawLine(box.x, box.y + box.height, box.x + box.width, box.y + box.height);
    }

    private void drawReplyRow(Graphics2D g, Review review, Rectangle box) {
        hoverShade(g, box);
        g.setColor(review.getRating() <= 2 ? Theme.TOMATO : Theme.GOLD);
        g.fillRect(box.x, box.y, 5, box.height);
        ReviewPanel.drawStars(g, box.x + 20, box.y + 20, review.getRating(), 8);
        g.setFont(Theme.BODY_BOLD);
        g.setColor(Theme.INK);
        g.drawString(fit(g, review.getUsername(), 220), box.x + 130, box.y + 25);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        drawRight(g, dayFormat.format(new Date(review.getTime())), box.x + box.width - 12, box.y + 25);
        g.setColor(Theme.INK_SOFT);
        g.drawString(fit(g, "\u201c" + review.getText() + "\u201d", box.width - 40), box.x + 20, box.y + 46);
        g.setColor(Theme.LINE);
        g.drawLine(box.x, box.y + box.height, box.x + box.width, box.y + box.height);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        int y = e.getY();
        if (handleHeaderClick(x, y)) return;
        for (int i = 0; i < stockBoxes.size(); i++) {
            if (stockBoxes.get(i).contains(x, y)) {
                app.openStockAlert(stock.get(stockPage * PER_PAGE + i).getItem());
                return;
            }
        }
        for (int i = 0; i < replyBoxes.size(); i++) {
            if (replyBoxes.get(i).contains(x, y)) {
                app.openReplyAlert(replies.get(replyPage * PER_PAGE + i).getReview());
                return;
            }
        }
        if (stockMore.contains(x, y)) {
            stockPage = (stockPage + 1) * PER_PAGE < stock.size() ? stockPage + 1 : 0;
        }
        if (replyMore.contains(x, y)) {
            replyPage = (replyPage + 1) * PER_PAGE < replies.size() ? replyPage + 1 : 0;
        }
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
}
