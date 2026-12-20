import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

/**
 * Custom text input. The panel that owns it passes key events from its KeyListener
 * to keyTyped() and keyPressed(). Tall boxes wrap their text onto several lines.
 */
public class TextBox {
    protected Rectangle bounds;
    protected StringBuilder text = new StringBuilder();
    protected String placeholder;
    protected boolean focused;
    protected int maxLength;
    protected boolean numbersOnly;
    protected boolean visible = true;

    public TextBox(String placeholder, int x, int y, int width) {
        this(placeholder, x, y, width, 38, 40);
    }

    public TextBox(String placeholder, int x, int y, int width, int height, int maxLength) {
        this.placeholder = placeholder;
        this.bounds = new Rectangle(x, y, width, height);
        this.maxLength = maxLength;
    }

    /** Text as it should appear on screen. PasswordBox overrides this to hide characters. */
    protected String getShownText() {
        return text.toString();
    }

    public void draw(Graphics2D g) {
        if (!visible) return;
        g.setColor(Theme.WHITE);
        g.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
        if (focused) {                       // a soft red ring shows where typing goes
            g.setColor(new java.awt.Color(0xD0, 0x11, 0x1B, 45));
            g.setStroke(new BasicStroke(6f));
            g.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
        }
        g.setColor(focused ? Theme.RED : Theme.LINE);
        g.setStroke(new BasicStroke(focused ? 2f : 1.5f));
        g.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
        g.setStroke(new BasicStroke(1f));

        g.setFont(Theme.BODY);
        FontMetrics fm = g.getFontMetrics();
        String shown = getShownText();
        String caret = focused ? "|" : "";
        if (shown.length() == 0 && !focused) {
            g.setColor(Theme.MUTED);
            g.drawString(placeholder, bounds.x + 14, bounds.y + (bounds.height <= 60 ? bounds.height / 2 + 5 : 26));
            return;
        }
        g.setColor(Theme.INK);
        if (bounds.height <= 60) {
            String visibleText = shown;
            while (fm.stringWidth(visibleText + "|") > bounds.width - 28 && visibleText.length() > 0) {
                visibleText = visibleText.substring(1);
            }
            g.drawString(visibleText + caret, bounds.x + 14, bounds.y + bounds.height / 2 + 5);
        } else {
            BasePanel.drawWrapped(g, shown + caret, bounds.x + 14, bounds.y + 26, bounds.width - 28, 19);
        }
    }

    public void keyTyped(KeyEvent e) {
        if (!focused) return;
        char c = e.getKeyChar();
        if (c == KeyEvent.VK_BACK_SPACE || c == KeyEvent.VK_ENTER || c == KeyEvent.VK_TAB || c < 32 || c == 127) {
            return;
        }
        if (numbersOnly && !Character.isDigit(c) && c != '.') {
            return;
        }
        if (text.length() < maxLength) {
            text.append(c);
        }
    }

    public void keyPressed(KeyEvent e) {
        if (focused && e.getKeyCode() == KeyEvent.VK_BACK_SPACE && text.length() > 0) {
            text.deleteCharAt(text.length() - 1);
        }
    }

    public void moveTo(int x, int y) {
        bounds.x = x;
        bounds.y = y;
    }

    public boolean contains(int x, int y) {
        return visible && bounds.contains(x, y);
    }

    public String getText() { return text.toString(); }

    public void setText(String value) {
        text.setLength(0);
        text.append(value);
    }

    public void clear() { text.setLength(0); }
    public boolean isFocused() { return focused; }
    public void setFocused(boolean focused) { this.focused = focused; }
    public void setNumbersOnly(boolean numbersOnly) { this.numbersOnly = numbersOnly; }
    public void setVisible(boolean visible) { this.visible = visible; if (!visible) focused = false; }
    public boolean isVisible() { return visible; }
    public Rectangle getBounds() { return bounds; }
}
