import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import javax.swing.Timer;

/**
 * Home page: the featured drinks orbiting up top, then a screen of drinks that tilts flat as you scroll, how ordering works and the truck.
 * The javax.swing.Timer lives right here and calls repaint(); the animation moves inside paint.
 */
public class WelcomePanel extends CustomerPanel implements MouseListener, KeyListener, ActionListener {
    private static final int PAGE_HEIGHT = 2060;
    private static final int SCREEN_X = 550;          // middle of the tilting screen
    private static final int SCREEN_Y = 1180;

    private Timer timer = new Timer(15, this);
    private OrbitCarousel carousel;
    private TiltShowcase showcase;

    private BobaButton startButton = new BobaButton("Order this", 64, 486, 170, 54, Theme.WHITE, Theme.INK);
    private LinkButton menuTextLink = new LinkButton("See the menu", 262, 499, Theme.WHITE);
    private BobaButton previousButton = new BobaButton("<", 64, 626, 46, 46, Theme.WHITE, Theme.INK);
    private BobaButton nextButton = new BobaButton(">", 120, 626, 46, 46, Theme.WHITE, Theme.INK);
    private BobaButton truckButton = new BobaButton("Order from the truck", 72, 1850, 230, 52, Theme.RED, Theme.WHITE);
    private LinkButton staffLink = new LinkButton("Staff side", 970, 2002, Theme.MUTED);

    public WelcomePanel(BobaApp app) {
        super(app);
        menuTextLink.setHoverColor(Theme.WHITE);
        menuTextLink.setLineColor(Theme.WHITE);
        staffLink.setHoverColor(Theme.WHITE);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        carousel = new OrbitCarousel(app.getMenu());  // picks up price and stock changes
        showcase = new TiltShowcase(app.getMenu());
        timer.start();
    }

    @Override
    public void onHide() {
        super.onHide();
        timer.stop();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        repaint();
        Toolkit.getDefaultToolkit().sync();   // keeps frames even on some computers
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        setContentHeight(PAGE_HEIGHT);
        drawHeader(g, BobaApp.WELCOME);
        drawCarousel(g);
        drawShowcase(g);
        drawSteps(g);
        drawTruck(g);
    }

    /** Matches the carousel's background, turning back to red as it scrolls out of view. */
    @Override
    protected Color barColor() {
        double gone = Math.max(0, Math.min(1, (getScroll() - 520) / 160.0));
        return BobaButton.mix(carousel.color(), Theme.RED, gone);
    }

    private void drawCarousel(Graphics2D g) {
        if (getScroll() >= Theme.HEIGHT) return;
        boolean paused = isHover(new Rectangle(560, 72, 540, 648)) || isHover(new Rectangle(64, 486, 360, 190));
        carousel.draw(g, paused);
        if (isHover(new Rectangle(0, 0, Theme.WIDTH, Theme.HEIGHT)) && carousel.contains(getPointer().x, getPointer().y)) {
            BobaButton.markPointerOver();
        }
        boolean any = !carousel.isEmpty();
        startButton.setVisible(any);
        previousButton.setVisible(any);
        nextButton.setVisible(any);
        startButton.draw(g);
        menuTextLink.draw(g);
        previousButton.draw(g);
        nextButton.draw(g);
        carousel.drawDots(g, 194, 645);
    }

    /** How far the screen has stood up: 0 when it first peeks in, 1 once it's in place. */
    private double tiltProgress() {
        return Math.max(0, Math.min(1, (getScroll() - 80) / 640.0));
    }

    private void drawShowcase(Graphics2D g) {
        g.setColor(Theme.MIST);
        g.fillRect(0, 720, getWidth(), 720);
        if (getScroll() == 0 || getScroll() >= 1440) return;   // not on screen
        double progress = tiltProgress();
        int slide = (int) Math.round(24 * (1 - progress));
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        drawCentered(g, "Pick your next", 834 + slide);
        g.setFont(Theme.HERO);
        drawCentered(g, "favorite drink", 898 + slide);

        boolean over = isHover(new Rectangle(70, 920, 960, 520));
        showcase.draw(g, SCREEN_X, SCREEN_Y, progress, over);
        if (over && showcase.itemAt(getPointer().x, getPointer().y, SCREEN_X, SCREEN_Y, progress) != null) {
            BobaButton.markPointerOver();
        }
    }

    private void drawCentered(Graphics2D g, String text, int y) {
        g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private void drawSteps(Graphics2D g) {
        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString("How ordering works", 72, 1534);
        String[] titles = {"Pick a drink", "Make it yours", "Pick up or delivery"};
        String[] texts = {"Teas, blended drinks, snacks and sweets, each with a real photo.",
                "Choose flavors and a topping, and watch the photo change to match.",
                "Get it at the truck window, or have it brought to your door."};
        for (int i = 0; i < 3; i++) {
            // each step rises into place a moment after the one before it
            double shown = reveal("step" + i, getScroll() > 1010, i * 0.14);
            Graphics2D step = appear(g, shown, 46);
            int x = 72 + i * 331;
            step.setColor(Theme.RED);
            step.fillRect(x, 1590, 270, 3);
            step.setFont(Theme.HEADING);
            step.setColor(Theme.INK);
            step.drawString(titles[i], x, 1666);
            step.setFont(Theme.BODY);
            step.setColor(Theme.MUTED);
            drawWrapped(step, texts[i], x, 1694, 270, 23);
            step.dispose();
        }
    }

    private void drawTruck(Graphics2D g) {
        g.setColor(Theme.INK);
        g.fillRect(0, 1760, getWidth(), PAGE_HEIGHT - 1760);
        g.setColor(Theme.WHITE);
        g.setFont(Theme.DISPLAY);
        Graphics2D heading = appear(g, reveal("truck", getScroll() > 1200, 0), 40);
        heading.drawString("Order from the truck", 72, 1828);
        heading.dispose();
        truckButton.draw(g);
        BufferedImage logo = ImageStore.load("logo.png");
        if (logo != null) ImageStore.drawFit(g, logo, 820, 1796, 232, 36);
        g.setFont(Theme.SMALL);
        g.setColor(new Color(255, 255, 255, 160));
        g.drawString("Bobablastic food truck, Texas", 72, 2021);
        staffLink.draw(g);
    }

    private void startOrder() {
        app.show(BobaApp.MENU);
    }

    /** Orders the drink in front of the carousel. */
    private void orderSelected() {
        if (!carousel.isEmpty()) app.openItem(carousel.getSelected());
        else startOrder();
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        if (handleHeaderClick(x, e.getY())) return;
        int y = pageY(e);
        if (previousButton.contains(x, y)) {
            carousel.previous();
        } else if (nextButton.contains(x, y)) {
            carousel.next();
        } else if (startButton.contains(x, y)) {
            orderSelected();
        } else if (menuTextLink.contains(x, y)) {
            startOrder();
        } else if (truckButton.contains(x, y)) {
            app.order();
        } else if (staffLink.contains(x, y)) {
            app.show(BobaApp.LOGIN);
        } else if (y < Theme.HEIGHT && carousel.click(x, y)) {
            orderSelected();
        } else if (y >= Theme.HEIGHT) {
            MenuItem item = showcase.itemAt(x, y, SCREEN_X, SCREEN_Y, tiltProgress());
            if (item != null) app.openItem(item);
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        for (BobaButton button : pressable()) button.setPressed(button.contains(e.getX(), pageY(e)));
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        for (BobaButton button : pressable()) button.setPressed(false);
    }

    private BobaButton[] pressable() {
        return new BobaButton[]{startButton, previousButton, nextButton, truckButton};
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) orderSelected();
        if (e.getKeyCode() == KeyEvent.VK_LEFT) carousel.previous();
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) carousel.next();
        if (e.getKeyCode() == KeyEvent.VK_DOWN) scrollBy(200);
        if (e.getKeyCode() == KeyEvent.VK_UP) scrollBy(-200);
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
