import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.io.InputStream;

/**
 * Shared colors, fonts and card drawing for the whole app.
 * Black, white and the red from the Bobablastic site.
 */
public class Theme {
    public static final Color WHITE = new Color(0xFF, 0xFF, 0xFF);
    public static final Color MIST = new Color(0xF3, 0xF3, 0xF5);        // page tint
    public static final Color MIST_DARK = new Color(0xEE, 0xEE, 0xF1);   // photo backdrop
    public static final Color INK = new Color(0x10, 0x10, 0x14);
    public static final Color INK_SOFT = new Color(0x3F, 0x3F, 0x46);
    public static final Color RED = new Color(0xD0, 0x11, 0x1B);         // Bobablastic red
    public static final Color RED_LIGHT = new Color(0xFF, 0x8A, 0x8F);
    public static final Color GOLD = new Color(0xF5, 0xA3, 0x00);        // rating stars
    public static final Color MATCHA = new Color(0x1E, 0x7F, 0x4F);
    public static final Color TARO = new Color(0x6D, 0x3F, 0xC4);
    public static final Color TOMATO = new Color(0xB0, 0x00, 0x20);
    public static final Color MUTED = new Color(0x6B, 0x6B, 0x73);
    public static final Color LINE = new Color(0xE2, 0xE2, 0xE7);
    public static final int CORNER = 14;

    private static final Font REGULAR = loadFont("Figtree-Regular.ttf", Font.PLAIN);
    private static final Font SEMI = loadFont("Figtree-SemiBold.ttf", Font.BOLD);
    private static final Font BOLD = loadFont("Figtree-Bold.ttf", Font.BOLD);
    private static final Font HEAVY = loadFont("Figtree-ExtraBold.ttf", Font.BOLD);

    public static final Font HERO = HEAVY.deriveFont(64f);
    public static final Font DISPLAY = HEAVY.deriveFont(44f);
    public static final Font TITLE = BOLD.deriveFont(30f);
    public static final Font HEADING = BOLD.deriveFont(20f);
    public static final Font LEAD = REGULAR.deriveFont(19f);
    public static final Font BODY = REGULAR.deriveFont(15f);
    public static final Font BODY_BOLD = SEMI.deriveFont(15f);
    public static final Font SMALL = REGULAR.deriveFont(13f);
    public static final Font SMALL_BOLD = SEMI.deriveFont(13f);
    public static final Font BUTTON = SEMI.deriveFont(15f);

    public static final int WIDTH = 1100;
    public static final int HEIGHT = 720;

    /** Loads a bundled font, falling back to SansSerif if the file cannot be read. */
    private static Font loadFont(String file, int fallbackStyle) {
        try (InputStream in = Theme.class.getResourceAsStream("/Fonts/" + file)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception e) {
            System.out.println("Could not load font " + file + ": " + e.getMessage());
        }
        return new Font("SansSerif", fallbackStyle, 12);
    }

    /** Soft shadow made of a few faint rings. Rings cost far less to draw than filled shapes. */
    public static void shadow(Graphics2D g, int x, int y, int w, int h, int arc, double strength) {
        int alpha = (int) Math.max(0, Math.min(255, 7 * strength));
        g.setColor(new Color(0x10, 0x10, 0x14, alpha));
        g.setStroke(new BasicStroke(3f));
        for (int i = 1; i <= 3; i++) {
            int grow = i * 2;
            g.drawRoundRect(x - grow, y - grow + 4, w + grow * 2, h + grow * 2, arc + grow * 2, arc + grow * 2);
        }
        g.setStroke(new BasicStroke(1f));
    }

    /** White card with a hairline edge. */
    public static void card(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(WHITE);
        g.fillRoundRect(x, y, w, h, CORNER, CORNER);
        g.setColor(LINE);
        g.drawRoundRect(x, y, w, h, CORNER, CORNER);
    }
}
