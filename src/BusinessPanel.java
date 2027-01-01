import java.awt.Color;
import java.awt.Graphics2D;

/** Shared top bar for the business (staff) screens. */
public abstract class BusinessPanel extends BasePanel {
    public static final int HEADER = 64;
    @Override
    protected java.awt.Color waveColor() {
        return Theme.INK;
    }

    private static final Color BAR = Theme.INK;   // black, so staff always know which side they're on
    protected LinkButton queueLink = new LinkButton("Order queue", 330, 20, Theme.WHITE);
    protected LinkButton alertsLink = new LinkButton("Alerts", 448, 20, Theme.WHITE);
    protected LinkButton reviewsLink = new LinkButton("Reviews", 556, 20, Theme.WHITE);
    protected LinkButton menuLink = new LinkButton("Menu & stock", 647, 20, Theme.WHITE);
    protected LinkButton salesLink = new LinkButton("Sales", 774, 20, Theme.WHITE);
    protected LinkButton messagesLink = new LinkButton("Messages", 844, 20, Theme.WHITE);
    protected LinkButton exitLink = new LinkButton("Leave staff side", 945, 20, Theme.RED_LIGHT);

    public BusinessPanel(BobaApp app) {
        super(app);
    }

    protected void drawHeader(Graphics2D g, String current) {
        g.setColor(BAR);
        g.fillRect(0, 0, getWidth(), HEADER);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.WHITE);
        g.drawString("Bobablastic", 28, 32);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.RED_LIGHT);
        Store staffStore = app.getStaffStore();
        g.drawString((staffStore == null ? "Staff side  \u00b7  " : "Staff  \u00b7  " + staffStore.getTitle() + "  \u00b7  ")
                + app.getOrders().getActiveCount(staffStore) + " open orders", 28, 50);
        int alerts = app.getAlertCount();            // low-stock items plus reviews waiting for a reply
        alertsLink.setLabel(alerts > 0 ? "Alerts (" + alerts + ")" : "Alerts");
        alertsLink.setTextColor(alerts > 0 ? Theme.GOLD : Theme.WHITE);
        alertsLink.setActive(current.equals(BobaApp.BIZ_ALERTS));
        queueLink.setActive(current.equals(BobaApp.BIZ_QUEUE));
        reviewsLink.setActive(current.equals(BobaApp.BIZ_REVIEWS));
        menuLink.setActive(current.equals(BobaApp.BIZ_MENU));
        salesLink.setActive(current.equals(BobaApp.BIZ_SALES));
        messagesLink.setActive(current.equals(BobaApp.BIZ_MESSAGES));
        messagesLink.draw(g);
        for (LinkButton link : new LinkButton[]{queueLink, alertsLink, reviewsLink, menuLink, salesLink, messagesLink, exitLink}) {
            link.setHoverColor(Theme.WHITE);
        }
        queueLink.draw(g);
        alertsLink.draw(g);
        reviewsLink.draw(g);
        menuLink.draw(g);
        salesLink.draw(g);
        exitLink.draw(g);
    }

    protected boolean handleHeaderClick(int x, int y) {
        if (y > HEADER) return false;
        if (queueLink.contains(x, y)) app.show(BobaApp.BIZ_QUEUE);
        else if (alertsLink.contains(x, y)) app.show(BobaApp.BIZ_ALERTS);
        else if (reviewsLink.contains(x, y)) app.show(BobaApp.BIZ_REVIEWS);
        else if (menuLink.contains(x, y)) app.show(BobaApp.BIZ_MENU);
        else if (salesLink.contains(x, y)) app.show(BobaApp.BIZ_SALES);
        else if (messagesLink.contains(x, y)) app.show(BobaApp.BIZ_MESSAGES);
        else if (exitLink.contains(x, y)) {
            app.setStaffStore(null);                 // signing out forgets the location
            app.show(BobaApp.WELCOME);
        }
        return true;
    }
}
