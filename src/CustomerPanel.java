import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Shared top bar for the customer screens: logo, page links and the order button. It stays put. */
public abstract class CustomerPanel extends BasePanel {
    public static final int HEADER = 72;
    private static final int LOGO_X = 48;
    private static final int LOGO_WIDTH = 176;

    protected LinkButton homeLink = new LinkButton("Home", 0, 24, Theme.WHITE);
    protected LinkButton aboutLink = new LinkButton("About", 0, 24, Theme.WHITE);
    protected LinkButton contactLink = new LinkButton("Contact", 0, 24, Theme.WHITE);
    protected LinkButton storesLink = new LinkButton("Stores", 0, 24, Theme.WHITE);
    protected LinkButton menuLink = new LinkButton("Menu", 0, 24, Theme.WHITE);
    protected LinkButton reviewsLink = new LinkButton("Reviews", 0, 24, Theme.WHITE);
    protected BobaButton orderButton = new BobaButton("Order", 920, 17, 132, 38, Theme.WHITE, Theme.RED);
    private String currentPage = "";
    // shared by every screen, so the line can glide from the last page's link to this one
    private static double lineX = -1;
    private static double lineWidth;
    private static long lineAt;

    public CustomerPanel(BobaApp app) {
        super(app);
    }

    /** The top bar's color. The home page overrides this to follow its background. */
    protected Color barColor() {
        return Theme.RED;
    }

    /** Screens call this while drawing to say which link is underlined. */
    protected void drawHeader(Graphics2D g, String current) {
        currentPage = current;
    }

    @Override
    protected int overlayHeight() {
        return HEADER;
    }

    @Override
    protected void drawOverlay(Graphics2D g) {
        // a shadow appears once the page has scrolled under the bar
        if (getScroll() > 4) {
            for (int i = 0; i < 8; i++) {
                g.setColor(new Color(0x10, 0x10, 0x14, 14 - i));
                g.fillRect(0, HEADER + i, getWidth(), 1);
            }
        }
        g.setColor(barColor());
        g.fillRect(0, 0, getWidth(), HEADER);

        BufferedImage logo = ImageStore.tinted("logo.png", Theme.WHITE);
        if (logo != null) {
            ImageStore.drawFit(g, logo, LOGO_X, 22, LOGO_WIDTH, 28);
        } else {
            g.setFont(Theme.TITLE);
            g.setColor(Theme.WHITE);
            g.drawString("Bobablastic", LOGO_X, 46);
        }

        orderButton.setLabel(app.getCartCount() > 0 ? "Order (" + app.getCartCount() + ")" : "Order");
        homeLink.setActive(currentPage.equals(BobaApp.WELCOME));
        menuLink.setActive(currentPage.equals(BobaApp.MENU));
        reviewsLink.setActive(currentPage.equals(BobaApp.REVIEWS));
        contactLink.setActive(currentPage.equals(BobaApp.CONTACT));
        storesLink.setActive(currentPage.equals(BobaApp.STORES));
        aboutLink.setActive(currentPage.equals(BobaApp.ABOUT));

        // links are lined up from the right, so longer labels never collide
        FontMetrics fm = g.getFontMetrics(Theme.BODY_BOLD);
        LinkButton[] links = {contactLink, reviewsLink, storesLink, menuLink, aboutLink, homeLink};
        int right = 884;
        for (LinkButton link : links) {
            right -= fm.stringWidth(link.getLabel()) + 4;
            link.moveTo(right, 24);
            link.setUnderline(false);
            link.setHoverColor(Theme.WHITE);
            link.draw(g);
            right -= 32;
        }
        orderButton.setTextColor(barColor());
        orderButton.draw(g);
        drawLine(g, links);
    }

    /** One underline for the whole bar. It slides to the hovered link, or else to the current page. */
    private void drawLine(Graphics2D g, LinkButton[] links) {
        java.awt.Point mouse = getPointer();
        LinkButton goal = null;
        for (LinkButton link : links) {
            if (link.isActive()) goal = link;
        }
        for (LinkButton link : links) {
            if (link.contains(mouse.x, mouse.y - getScroll())) goal = link;
        }
        if (goal == null) {
            lineX = -1;
            return;
        }
        double x = goal.getBounds().x + 2;
        double width = goal.getBounds().width - 4;
        long now = System.nanoTime();
        double step = 1 - Math.exp(-Math.min(0.016, (now - lineAt) / 1e9) * 16);
        lineAt = now;
        if (lineX < 0) {
            lineX = x;
            lineWidth = width;
        }
        lineX += (x - lineX) * step;
        lineWidth += (width - lineWidth) * step;
        if (Math.abs(x - lineX) > 0.5 || Math.abs(width - lineWidth) > 0.5) keepMoving();
        g.setColor(Theme.WHITE);
        g.fill(new java.awt.geom.RoundRectangle2D.Double(lineX, 49, lineWidth, 3, 3, 3));
    }

    /** Returns true if the click was on the top bar and was handled. Takes screen coordinates. */
    protected boolean handleHeaderClick(int x, int y) {
        if (y > HEADER) return false;
        if (x >= LOGO_X && x <= LOGO_X + LOGO_WIDTH) {
            app.show(BobaApp.WELCOME);
        } else if (homeLink.contains(x, y)) {
            if (currentPage.equals(BobaApp.WELCOME)) scrollTo(0);   // already home: just glide back to the top
            else app.show(BobaApp.WELCOME);
        } else if (menuLink.contains(x, y)) {
            app.show(BobaApp.MENU);
        } else if (aboutLink.contains(x, y)) {
            app.show(BobaApp.ABOUT);
        } else if (contactLink.contains(x, y)) {
            app.show(BobaApp.CONTACT);
        } else if (storesLink.contains(x, y)) {
            app.show(BobaApp.STORES);
        } else if (orderButton.contains(x, y)) {
            app.order();
        } else if (reviewsLink.contains(x, y)) {
            app.show(BobaApp.REVIEWS);
        }
        return true;
    }
}
