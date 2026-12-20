import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Custom button built from a Rectangle. The panel that owns it checks clicks in its
 * MouseListener with contains(x, y). Subclasses override draw() for other looks.
 */
public class BobaButton {
    protected Rectangle bounds;
    protected String label;
    protected Color fill;
    protected Color textColor;
    protected boolean pressed;
    protected boolean enabled = true;
    protected boolean visible = true;

    // where the mouse is while a screen is being drawn, so buttons can show a hover state
    private static int pointerX = -1;
    private static int pointerY = -1;
    private static boolean pointerOverButton;
    private static boolean animating;      // some button is part way through its hover change

    private double glow;                   // 0 at rest, 1 fully hovered
    private long glowAt;

    public BobaButton(String label, int x, int y, int width, int height) {
        this(label, x, y, width, height, Theme.RED, Theme.WHITE);
    }

    public BobaButton(String label, int x, int y, int width, int height, Color fill, Color textColor) {
        this.label = label;
        this.bounds = new Rectangle(x, y, width, height);
        this.fill = fill;
        this.textColor = textColor;
    }

    public static void setPointer(int x, int y) {
        pointerX = x;
        pointerY = y;
    }

    public static void clearPointerHit() {
        pointerOverButton = false;
        animating = false;
    }
    public static boolean isAnimating() { return animating; }
    public static boolean isPointerOverButton() { return pointerOverButton; }
    /** For clickable things that aren't buttons, so they get the hand cursor too. */
    public static void markPointerOver() { pointerOverButton = true; }

    /** True if the mouse is over this button; also remembers that the hand cursor is needed. */
    protected boolean isHovered() {
        boolean over = visible && enabled && bounds.contains(pointerX, pointerY);
        if (over) pointerOverButton = true;
        return over;
    }

    /** Moves the hover amount a step toward where it should be, so nothing snaps. */
    protected double glow(boolean hover) {
        long now = System.nanoTime();
        double seconds = Math.min(0.016, (now - glowAt) / 1e9);
        glowAt = now;
        double goal = hover ? 1 : 0;
        glow += (goal - glow) * (1 - Math.exp(-seconds * 16));
        if (Math.abs(goal - glow) < 0.02) glow = goal;
        else animating = true;
        return glow;
    }

    public void draw(Graphics2D page) {
        if (!visible) return;
        boolean hover = isHovered();
        double amount = glow(hover);
        Graphics2D g = (Graphics2D) page.create();
        g.translate(0, pressed ? 1 : -2 * amount);
        int arc = 12;
        if (amount > 0 && !pressed) {
            Theme.shadow(g, bounds.x, bounds.y, bounds.width, bounds.height, arc, 1.4 * amount);
        }
        g.setColor(!enabled ? Theme.LINE : mix(fill, Color.WHITE, 0.12 * amount));
        g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, arc, arc);
        g.setFont(Theme.BUTTON);
        g.setColor(enabled ? textColor : Theme.MUTED);
        drawCenteredLabel(g, 0);
        g.dispose();
    }

    protected static Color mix(Color a, Color b, double amount) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * amount),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * amount),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * amount));
    }

    protected void drawCenteredLabel(Graphics2D g, int offset) {
        FontMetrics fm = g.getFontMetrics();
        int tx = bounds.x + (bounds.width - fm.stringWidth(label)) / 2;
        int ty = bounds.y + offset + (bounds.height + fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(label, tx, ty);
    }

    public boolean contains(int x, int y) {
        return visible && enabled && bounds.contains(x, y);
    }

    public boolean contains(java.awt.Point p) {
        return contains(p.x, p.y);
    }

    public void setPressed(boolean pressed) { this.pressed = pressed; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setVisible(boolean visible) { this.visible = visible; }
    public void setTextColor(Color textColor) { this.textColor = textColor; }
    public void setLabel(String label) { this.label = label; }
    public String getLabel() { return label; }
    public Rectangle getBounds() { return bounds; }
    public boolean isVisible() { return visible; }

    public void moveTo(int x, int y) {
        bounds.x = x;
        bounds.y = y;
    }

    protected void outline(Graphics2D g, Color color, float width) {
        g.setColor(color);
        g.setStroke(new BasicStroke(width));
        g.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
        g.setStroke(new BasicStroke(1f));
    }
}
