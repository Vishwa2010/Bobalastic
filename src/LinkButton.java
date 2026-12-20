import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** Text-only button, used for navigation. Draws an underline when it is the current page. */
public class LinkButton extends BobaButton {
    private boolean active;
    private Font font;
    private Color hoverColor = Theme.RED;
    private Color lineColor = Theme.RED;
    private boolean underline = true;      // the top bar draws one sliding line instead

    public LinkButton(String label, int x, int y, Color textColor) {
        this(label, x, y, textColor, Theme.BODY_BOLD);
    }

    public LinkButton(String label, int x, int y, Color textColor, Font font) {
        super(label, x, y, label.length() * 8 + 6, 28, textColor, textColor);
        this.font = font;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!visible) return;
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        bounds.width = fm.stringWidth(label) + 4;
        boolean hover = isHovered();
        g.setColor(!enabled ? Theme.MUTED : hover ? hoverColor : textColor);
        int baseline = bounds.y + 19;
        g.drawString(label, bounds.x + 2, baseline);
        if (underline && (active || hover)) {
            g.setColor(lineColor);
            g.fillRoundRect(bounds.x + 2, baseline + 6, bounds.width - 4, 3, 3, 3);
        }
    }

    public void setActive(boolean active) { this.active = active; }
    public void setHoverColor(Color color) { hoverColor = color; }
    public void setLineColor(Color color) { lineColor = color; }
    public boolean isActive() { return active; }
    public void setUnderline(boolean underline) { this.underline = underline; }
}
