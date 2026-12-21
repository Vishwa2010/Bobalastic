import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Parent of every screen. Holds a link to the app and shared drawing helpers, and gives every
 * screen website-style behavior: smooth mouse wheel scrolling and hover effects.
 * Each screen subclass implements MouseListener and KeyListener itself.
 */
public abstract class BasePanel extends JPanel implements MouseWheelListener, MouseMotionListener {
    protected BobaApp app;

    private double scroll;                 // how far down the page is drawn right now
    private double scrollTarget;           // where the wheel asked it to go
    private static final double SPRING = 240;   // higher follows the wheel more tightly
    private double velocity;               // pixels a second
    private long lastScrolled;
    private long enteredAt;                // for the change from one page to the next
    private BufferedImage leaving;         // picture of the last page, fading away over this one
    private static final double WAVE = 0.72;     // seconds the wave takes to sweep a page change
    private static final double FLIGHT = 0.46;   // seconds a photo takes to fly to its new spot
    private double changeTime = WAVE;
    private BufferedImage flyPhoto;
    private Rectangle flyFrom;
    private Rectangle flyTo;
    private HashMap<String, Long> liftTimes = new HashMap<String, Long>();
    private HashMap<String, Long> reveals = new HashMap<String, Long>();
    private int contentHeight = Theme.HEIGHT;
    private int mouseX = -1;
    private int mouseY = -1;
    private long lastTick;
    private boolean stillMoving;
    private HashMap<String, Double> lifts = new HashMap<String, Double>();

    private java.awt.Point pressedAt;
    private boolean dragged;
    private boolean clickSent;
    private boolean draggingBar;           // the scroll bar is being pulled

    /** Runs only while something is easing into place, then stops itself. */
    private Timer motion = new Timer(15, new ActionListener() {
        @Override
        public void actionPerformed(ActionEvent e) {
            step();
        }
    });

    public BasePanel(BobaApp app) {
        this.app = app;
        setPreferredSize(new java.awt.Dimension(Theme.WIDTH, Theme.HEIGHT));
        setBackground(Theme.WHITE);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);   // lets the Tab key reach our KeyListener
        addMouseWheelListener(this);
        addMouseMotionListener(this);
    }

    /** Called right before the screen is shown, to refresh what it displays. */
    public abstract void onShow();

    /** Called when the app switches away from this screen. */
    public void onHide() {
        motion.stop();
    }

    /** Each screen draws its page here. Coordinates are page coordinates, so they scroll. */
    protected abstract void drawScreen(Graphics2D g);

    /** Drawn on top of the page and never scrolls. Used for the header bar. */
    protected void drawOverlay(Graphics2D g) { }

    /** Height of the overlay at the top, so things hidden under it don't react to the mouse. */
    protected int overlayHeight() {
        return 0;
    }

    /**
     * Java drops a click if the mouse moves at all while the button is down, which happens
     * easily on a trackpad. A press and release close together still count as a click here.
     */
    @Override
    protected void processMouseEvent(MouseEvent e) {
        if (e.getID() == MouseEvent.MOUSE_PRESSED) {
            pressedAt = e.getPoint();
            dragged = false;
            clickSent = false;
            draggingBar = e.getX() >= getWidth() - 16 && e.getY() > overlayHeight() && contentHeight > Theme.HEIGHT;
            if (draggingBar) dragBar(e.getY());
        }
        if (e.getID() == MouseEvent.MOUSE_CLICKED && (clickSent || draggingBar)) return;
        super.processMouseEvent(e);
        if (e.getID() == MouseEvent.MOUSE_RELEASED && dragged && !draggingBar && pressedAt != null
                && pressedAt.distance(e.getPoint()) <= 10) {
            super.processMouseEvent(new MouseEvent(this, MouseEvent.MOUSE_CLICKED, e.getWhen(), e.getModifiersEx(),
                    e.getX(), e.getY(), 1, false, e.getButton()));
            clickSent = true;
        }
    }

    /** Moves the page to match where the scroll bar was pulled to. */
    private void dragBar(int mouse) {
        int top = overlayHeight() + 6;
        int track = Theme.HEIGHT - top - 6;
        int size = Math.max(48, track * Theme.HEIGHT / contentHeight);
        double along = Math.max(0, Math.min(1, (mouse - top - size / 2.0) / (track - size)));
        scroll = scrollTarget = along * maxScroll();
        velocity = 0;
        lastScrolled = System.nanoTime();
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        requestFocus();
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        BobaButton.clearPointerHit();
        double changed = Math.max(0, Math.min(1, (System.nanoTime() - enteredAt) / 1e9 / changeTime));
        double settled = easeOut(changed);
        int offset = getScroll();
        boolean underOverlay = mouseY < overlayHeight();
        BobaButton.setPointer(underOverlay ? -1 : mouseX, underOverlay ? -1 : mouseY + offset);
        boolean changing = leaving != null && changed < 1;
        boolean flight = changing && flyPhoto != null;
        Graphics2D page = (Graphics2D) g2.create();
        double rise = changing && !flight ? (1 - easeOut((changed - 0.5) * 2)) * 40 : (1 - settled) * 18;
        page.translate(0, rise - offset);               // a new page rises into place
        drawScreen(page);
        page.dispose();
        BobaButton.setPointer(mouseX, mouseY);
        drawOverlay(g2);
        if (flight) {
            drawFlight(g2, changed);
        } else if (changing) {
            drawWave(g2, changed);
        }
        if (changed < 1) {
            keepMoving();
        } else {
            leaving = null;
            flyPhoto = null;
        }
        if (BobaButton.isAnimating()) keepMoving();
        drawScrollBar(g2);
        g2.dispose();

        int cursor = BobaButton.isPointerOverButton() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR;
        if (getCursor().getType() != cursor) {
            setCursor(Cursor.getPredefinedCursor(cursor));
        }
    }

    /** A picture of the page as it looks now, sharp on high resolution screens. */
    public BufferedImage snapshot() {
        if (getWidth() == 0 || getGraphicsConfiguration() == null) return null;
        AffineTransform screen = getGraphicsConfiguration().getDefaultTransform();
        BufferedImage picture = getGraphicsConfiguration().createCompatibleImage(
                (int) (getWidth() * screen.getScaleX()), (int) (getHeight() * screen.getScaleY()));
        Graphics2D g = picture.createGraphics();
        g.scale(screen.getScaleX(), screen.getScaleY());
        paint(g);
        g.dispose();
        return picture;
    }

    /** Called by the app so this page can sweep in over the one being left. */
    public void comeFrom(BufferedImage old) {
        leaving = old;
        changeTime = WAVE;
    }

    /** Like comeFrom, but one photo travels from where it was to where it now belongs. */
    public void flyIn(BufferedImage old, BufferedImage photo, Rectangle from, Rectangle to) {
        leaving = old;
        flyPhoto = old == null ? null : photo;
        flyFrom = from;
        flyTo = to;
        changeTime = FLIGHT;
    }

    /** True while a photo is still on its way, so the page shouldn't draw its own copy yet. */
    protected boolean isFlying() {
        return flyPhoto != null && System.nanoTime() - enteredAt < FLIGHT * 1e9;
    }

    /** The color of the wave that sweeps this page in. */
    protected Color waveColor() {
        return Theme.RED;
    }

    private static double easeOut(double t) {
        return 1 - Math.pow(1 - Math.max(0, Math.min(1, t)), 3);
    }

    private static double easeInOut(double t) {
        t = Math.max(0, Math.min(1, t));
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    /**
     * Tea pours up over the old page, then drains off the top to uncover the new one.
     * Boba pearls ride along the edge and the logo passes through the middle.
     */
    private void drawWave(Graphics2D g, double t) {
        int w = getWidth();
        int h = getHeight();
        boolean filling = t < 0.5;
        double edge = h + 70 - (h + 140) * easeInOut(filling ? t * 2 : (t - 0.5) * 2);
        double swell = 34 * Math.sin(Math.PI * (filling ? t * 2 : (t - 0.5) * 2));

        Path2D liquid = new Path2D.Double();
        liquid.moveTo(0, filling ? h + 80 : -80);
        for (int x = 0; x <= w; x += 20) {
            liquid.lineTo(x, edge + swell * Math.sin(x / 140.0 + t * 11));
        }
        liquid.lineTo(w, filling ? h + 80 : -80);
        liquid.closePath();

        if (filling) {                                   // the old page shows above the tea
            Graphics2D old = (Graphics2D) g.create();
            old.drawImage(leaving, 0, 0, w, h, null);
            old.dispose();
        }
        g.setColor(waveColor());
        g.fill(liquid);

        g.setColor(Theme.INK);
        for (int i = 0; i < 26; i++) {
            double x = (i * 97 + 31) % w;
            double depth = 26 + (i * 53) % 90;
            double y = edge + swell * Math.sin(x / 140.0 + t * 11) + (filling ? depth : -depth);
            int size = 14 + (i * 7) % 18;
            g.fillOval((int) x - size / 2, (int) y - size / 2, size, size);
        }

        BufferedImage logo = ImageStore.tinted("logo.png", Theme.WHITE);
        double middle = 1 - Math.min(1, Math.abs(t - 0.5) / 0.22);
        if (logo != null && middle > 0) {
            Graphics2D mark = (Graphics2D) g.create();
            mark.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) easeOut(middle)));
            ImageStore.drawFit(mark, logo, w / 2 - 180, (int) (h / 2 - 30 - (t - 0.5) * 120), 360, 60);
            mark.dispose();
        }
    }

    /** The old page fades while the chosen photo grows into its place on the new one. */
    private void drawFlight(Graphics2D g, double t) {
        Graphics2D old = (Graphics2D) g.create();
        old.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - easeOut(t))));
        old.drawImage(leaving, 0, 0, getWidth(), getHeight(), null);
        old.dispose();
        double e = easeInOut(t);
        int x = (int) Math.round(flyFrom.x + (flyTo.x - flyFrom.x) * e);
        int y = (int) Math.round(flyFrom.y + (flyTo.y - flyFrom.y) * e);
        int width = (int) Math.round(flyFrom.width + (flyTo.width - flyFrom.width) * e);
        int height = (int) Math.round(flyFrom.height + (flyTo.height - flyFrom.height) * e);
        ImageStore.drawProduct(g, flyPhoto, x, y, width, height, Theme.MIST_DARK);
    }

    /** Asks for another frame soon, for things that are still animating. */
    /** Puts text, such as a phone number, on the clipboard. */
    protected static void copy(String text) {
        java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new java.awt.datatransfer.StringSelection(text), null);
    }

    protected void keepMoving() {
        stillMoving = true;
        startMotion();
    }

    /** Lets entrance animations play again, for the keys that start with prefix. */
    protected void resetReveals(String prefix) {
        reveals.keySet().removeIf(key -> key.startsWith(prefix));
    }

    // ---- scrolling ----

    public int getScroll() {
        return (int) Math.round(scroll);
    }

    /** Screens call this while drawing to say how tall their page is. */
    protected void setContentHeight(int height) {
        contentHeight = Math.max(Theme.HEIGHT, height);
        if (scrollTarget > maxScroll()) {
            scrollTarget = maxScroll();
            startMotion();
        }
    }

    private int maxScroll() {
        return contentHeight - Theme.HEIGHT;
    }

    public void scrollTo(double y) {
        scrollTarget = Math.max(0, Math.min(maxScroll(), y));
        startMotion();
    }

    public void scrollBy(double amount) {
        scrollTo(scrollTarget + amount);
    }

    public void resetScroll() {
        scroll = 0;
        scrollTarget = 0;
        velocity = 0;
        lastScrolled = 0;
        enteredAt = System.nanoTime();
        lifts.clear();
        liftTimes.clear();
        leaving = null;
        flyPhoto = null;
        reveals.clear();
    }

    /** Page y of a mouse event, which includes how far the page is scrolled. */
    protected int pageY(MouseEvent e) {
        return e.getY() + getScroll();
    }

    private void startMotion() {
        if (!motion.isRunning()) {
            lastTick = System.nanoTime();
            motion.start();
        }
    }

    /**
     * Moves the page like it is on a spring that never bounces: it picks up speed gently,
     * then settles softly. Based on real time, so it feels the same on a slow computer.
     */
    private void step() {
        long now = System.nanoTime();
        double seconds = Math.min(0.05, (now - lastTick) / 1e9);
        lastTick = now;
        for (double left = seconds; left > 0; left -= 0.004) {
            double h = Math.min(0.004, left);
            velocity += (SPRING * (scrollTarget - scroll) - 2 * Math.sqrt(SPRING) * velocity) * h;
            scroll += velocity * h;
        }
        boolean scrolling = Math.abs(scrollTarget - scroll) > 0.5 || Math.abs(velocity) > 8;
        if (scrolling) {
            lastScrolled = now;
        } else {
            scroll = scrollTarget;
            velocity = 0;
        }
        if (!scrolling && !stillMoving) motion.stop();
        stillMoving = false;
        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    /** A thin bar on the right showing where you are. It fades away when the page is still. */
    private void drawScrollBar(Graphics2D g) {
        double idle = (System.nanoTime() - lastScrolled) / 1e9;
        boolean near = mouseX >= getWidth() - 24 || draggingBar;   // stays while you reach for it
        if (near) idle = 0;
        if (contentHeight <= Theme.HEIGHT || idle > 1.2) return;
        int top = overlayHeight() + 6;
        int track = Theme.HEIGHT - top - 6;
        int size = Math.max(48, track * Theme.HEIGHT / contentHeight);
        int y = top + (int) ((track - size) * Math.max(0, Math.min(1, scroll / maxScroll())));
        int alpha = (int) (120 * Math.min(1, (1.2 - idle) / 0.4));
        g.setColor(new Color(0x70, 0x70, 0x78, alpha));
        g.fillRoundRect(getWidth() - 10, y, 6, size, 6, 6);
        stillMoving = true;
        startMotion();
    }

    // ---- entrance animations ----

    /**
     * Goes from 0 to 1 over about half a second, starting the first time inView is true
     * (plus an optional delay, so neighbors can follow one another).
     */
    protected double reveal(String key, boolean inView, double delay) {
        if (!reveals.containsKey(key)) {
            if (!inView) return 0;
            long uncovered = leaving == null ? 0 : enteredAt + (long) (changeTime * 0.6e9);
            reveals.put(key, Math.max(System.nanoTime(), uncovered));
        }
        double t = Math.max(0, Math.min(1, ((System.nanoTime() - reveals.get(key)) / 1e9 - delay) / 0.55));
        if (t < 1) {
            stillMoving = true;
            startMotion();
        }
        return 1 - Math.pow(1 - t, 3);
    }

    /** A copy of g that is faded and pushed down by however much is still left to reveal. */
    protected static Graphics2D appear(Graphics2D g, double amount, int rise) {
        Graphics2D copy = (Graphics2D) g.create();
        copy.translate(0, (1 - amount) * rise);
        copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) amount));
        return copy;
    }

    // ---- hover ----

    /** True if the mouse is over this part of the page. */
    protected boolean isHover(Rectangle area) {
        return mouseY >= overlayHeight() && area.contains(mouseX, mouseY + getScroll());
    }

    /** The mouse position in page coordinates. */
    protected java.awt.Point getPointer() {
        return new java.awt.Point(mouseX, mouseY + getScroll());
    }

    /** Eases from 0 to 1 while hovered and back again. Each thing that lifts has its own key. */
    protected double lift(String key, boolean hovered) {
        double value = lifts.containsKey(key) ? lifts.get(key) : 0;
        double goal = hovered ? 1 : 0;
        long now = System.nanoTime();
        double seconds = liftTimes.containsKey(key) ? Math.min(0.016, (now - liftTimes.get(key)) / 1e9) : 0.016;
        liftTimes.put(key, now);
        value += (goal - value) * (1 - Math.exp(-seconds * 15));
        if (Math.abs(goal - value) < 0.02) {
            value = goal;
        } else {
            stillMoving = true;
            startMotion();
        }
        lifts.put(key, value);
        return value;
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        scrollBy(e.getPreciseWheelRotation() * 56);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        repaint();
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        dragged = true;
        if (draggingBar) dragBar(e.getY());
        mouseMoved(e);
    }

    // ---- text helpers ----

    /** Draws left-aligned text that wraps at maxWidth. Returns the y below the last line. */
    public static int drawWrapped(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                g.drawString(line.toString(), x, y);
                y += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, y);
            y += lineHeight;
        }
        return y;
    }

    /** How many lines drawWrapped will use for this text. */
    public static int lineCount(FontMetrics fm, String text, int maxWidth) {
        int lines = 1;
        String line = "";
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > maxWidth && line.length() > 0) {
                lines++;
                line = word;
            } else {
                line = test;
            }
        }
        return lines;
    }

    /** Cuts text to fit a width and adds "..." if it was too long. */
    public static String fit(Graphics2D g, String text, int maxWidth) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) return text;
        while (text.length() > 0 && fm.stringWidth(text + "...") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    /** Right-aligns a string so it ends at rightX. */
    public static void drawRight(Graphics2D g, String text, int rightX, int y) {
        g.drawString(text, rightX - g.getFontMetrics().stringWidth(text), y);
    }
}
