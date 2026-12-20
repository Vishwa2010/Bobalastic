import java.awt.Color;
import java.awt.Graphics2D;

/** A rounded pill used for picking flavors, tips and other options. Shows a filled state when selected. */
public class ChipButton extends BobaButton {
    private boolean selected;
    private Color accent;
    private Color banner;            // set when the chip sits on a colored band

    public ChipButton(String label, int x, int y, int width) {
        this(label, x, y, width, Theme.INK);
    }

    public ChipButton(String label, int x, int y, int width, Color accent) {
        super(label, x, y, width, 30, accent, Theme.WHITE);
        this.accent = accent;
    }

    /** Width that fits the label at the chip font. */
    public static int widthFor(String label) {
        return label.length() * 7 + 26;
    }

    @Override
    public void draw(Graphics2D g) {
        if (!visible) return;
        int arc = 10;
        boolean hover = isHovered();
        double amount = glow(hover);
        if (banner != null) {
            g.setColor(mix(banner, Theme.WHITE, selected ? 1 : 0.78 + 0.22 * amount));
        } else if (selected) {
            g.setColor(accent);
            g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, arc, arc);
            g.setColor(Theme.WHITE);
        } else {
            g.setColor(mix(Theme.WHITE, Theme.MIST, amount));
            g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, arc, arc);
            outline(g, mix(Theme.LINE, Theme.INK, amount), 1.2f);
            g.setColor(enabled ? Theme.INK : Theme.MUTED);
        }
        g.setFont(Theme.SMALL_BOLD);
        drawCenteredLabel(g, 0);
    }

    public void setBanner(Color banner) { this.banner = banner; }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
}
