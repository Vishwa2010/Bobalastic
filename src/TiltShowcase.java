import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * A big dark "screen" that lies tilted back and stands up flat as the page is scrolled to it.
 * On the screen two rows of drinks slide past in opposite directions.
 *
 * Java2D has no 3D, so the tilt is done by hand: the screen is drawn into a picture first, then
 * copied one row at a time, with rows that are "farther away" drawn narrower.
 */
public class TiltShowcase {
    private static final int W = 960;
    private static final int H = 520;
    private static final int PITCH = MiniDrink.WIDTH + 16;
    private static final double CAMERA = 1000;           // distance of the viewer from the page
    private static final double TILT = 20;               // degrees at the start
    private static final double SPEED = 34;              // pixels a second

    private MiniDrink head;                              // first node of the circular linked list
    private int count;
    private double travelled;
    private double speed = SPEED;
    private long lastFrame;
    private BufferedImage picture = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB_PRE);
    // room for the tilted copy, which is wider than the screen near the bottom
    private BufferedImage tilted = new BufferedImage(1200, 640, BufferedImage.TYPE_INT_ARGB_PRE);

    // where each tile was last drawn, in screen-picture coordinates
    private ArrayList<double[]> tiles = new ArrayList<double[]>();
    private ArrayList<MenuItem> tileItems = new ArrayList<MenuItem>();

    public TiltShowcase(MenuManager menu) {
        MiniDrink tail = null;
        for (MenuItem item : menu.getItems()) {
            if (count == 12 || ImageStore.load(item.getImageFile()) == null) continue;
            MiniDrink drink = new MiniDrink(item);
            if (head == null) head = drink;
            else tail.setNext(drink);
            tail = drink;
            count++;
        }
        if (tail != null) tail.setNext(head);            // the last one points back to the first
    }

    /** progress runs from 0 (tilted) to 1 (flat). cx, cy is the middle of the screen on the page. */
    public void draw(Graphics2D g, int cx, int cy, double progress, boolean paused) {
        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0 : Math.min(0.05, (now - lastFrame) / 1e9);
        lastFrame = now;
        speed += ((paused ? 0 : SPEED) - speed) * (1 - Math.exp(-seconds * 6));
        travelled += speed * seconds;

        double angle = Math.toRadians(TILT * (1 - progress));
        double scale = 1.05 - 0.05 * progress;
        drawShadow(g, cx, cy, angle, scale);
        if (progress > 0.999) {
            Graphics2D flat = (Graphics2D) g.create();   // drawn straight on, so it stays sharp
            flat.translate(cx - W / 2, cy - H / 2);
            drawScreenFace(flat, true);
            flat.dispose();
        } else {
            Graphics2D p = picture.createGraphics();
            p.setComposite(AlphaComposite.Clear);
            p.fillRect(0, 0, W, H);
            p.setComposite(AlphaComposite.SrcOver);
            p.setRenderingHints(g.getRenderingHints());
            drawScreenFace(p, false);
            p.dispose();
            drawTilted(g, cx, cy, angle, scale);
        }
    }

    /** How much bigger or smaller a row looks, y pixels below the middle of the screen. */
    private static double depth(double y, double angle) {
        return CAMERA / (CAMERA - y * Math.sin(angle));
    }

    /** Works on the raw pixels, which is far quicker than drawing hundreds of thin strips. */
    private void drawTilted(Graphics2D g, int cx, int cy, double angle, double scale) {
        int[] from = ((DataBufferInt) picture.getRaster().getDataBuffer()).getData();
        int[] to = ((DataBufferInt) tilted.getRaster().getDataBuffer()).getData();
        int width = tilted.getWidth();
        int height = tilted.getHeight();
        Arrays.fill(to, 0);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (int line = 0; line < height; line++) {
            double seen = (line - height / 2 + 0.5) / scale;
            double y = seen * CAMERA / (CAMERA * cos + seen * sin);    // which line of the picture lands here
            int source = (int) Math.floor(y + H / 2.0);
            if (source < 0 || source >= H) continue;
            double zoom = depth(y, angle) * scale;
            int half = (int) (W / 2.0 * zoom);
            int left = Math.max(0, width / 2 - half);
            int right = Math.min(width, width / 2 + half);
            double step = 1 / zoom;
            double x = W / 2.0 + (left - width / 2 + 0.5) * step;
            for (int column = left; column < right; column++, x += step) {
                to[line * width + column] = from[source * W + Math.max(0, Math.min(W - 1, (int) x))];
            }
        }
        g.drawImage(tilted, cx - width / 2, cy - height / 2, null);
    }

    private void drawShadow(Graphics2D g, int cx, int cy, double angle, double scale) {
        double cos = Math.cos(angle);
        double top = -H / 2.0 * cos * depth(-H / 2.0, angle) * scale;
        double bottom = H / 2.0 * cos * depth(H / 2.0, angle) * scale;
        double topHalf = W / 2.0 * depth(-H / 2.0, angle) * scale;
        double bottomHalf = W / 2.0 * depth(H / 2.0, angle) * scale;
        Polygon outline = new Polygon(
                new int[]{(int) (cx - topHalf + 20), (int) (cx + topHalf - 20),
                        (int) (cx + bottomHalf - 20), (int) (cx - bottomHalf + 20)},
                new int[]{(int) (cy + top + 38), (int) (cy + top + 38),
                        (int) (cy + bottom - 4), (int) (cy + bottom - 4)}, 4);
        // wider and wider faint rounded outlines add up to a soft edge
        Graphics2D soft = (Graphics2D) g.create();
        soft.setColor(new Color(0x10, 0x10, 0x14, 7));
        for (int i = 1; i <= 7; i++) {
            soft.setStroke(new BasicStroke(40 + i * 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            soft.draw(outline);
        }
        soft.dispose();
    }

    /** The screen itself, drawn with its top left corner at 0, 0. */
    private void drawScreenFace(Graphics2D g, boolean highDetail) {
        g.setColor(new Color(0x22, 0x22, 0x22));
        g.fillRoundRect(0, 0, W, H, 60, 60);
        g.setColor(new Color(0x6C, 0x6C, 0x6C));
        g.setStroke(new BasicStroke(4f));
        g.drawRoundRect(2, 2, W - 4, H - 4, 56, 56);
        g.setStroke(new BasicStroke(1f));

        Graphics2D inside = (Graphics2D) g.create();
        inside.clip(new RoundRectangle2D.Double(20, 20, W - 40, H - 40, 32, 32));
        inside.setColor(Theme.MIST_DARK);
        inside.fillRect(20, 20, W - 40, H - 40);
        tiles.clear();
        tileItems.clear();
        if (head != null) {
            drawRow(inside, head, 34, -travelled, highDetail);
            MiniDrink halfway = head;
            for (int i = 0; i < count / 2; i++) halfway = halfway.getNext();
            drawRow(inside, halfway, 266, travelled, highDetail);
        }
        inside.dispose();
    }

    /** Walks once around the circular list, placing each drink along the row. */
    private void drawRow(Graphics2D g, MiniDrink start, int y, double shift, boolean highDetail) {
        double length = Math.max(count * PITCH, W + PITCH);
        MiniDrink drink = start;
        for (int i = 0; i < count; i++) {
            double x = ((i * PITCH + shift) % length + length) % length - MiniDrink.WIDTH;
            if (x < W && x + MiniDrink.WIDTH > 0) {
                drink.draw(g, x, y, highDetail);
                tiles.add(new double[]{x, y});
                tileItems.add(drink.getItem());
            }
            drink = drink.getNext();
        }
    }

    /** The drink under this page point, however far the screen is tilted, or null. */
    public MenuItem itemAt(int px, int py, int cx, int cy, double progress) {
        double angle = Math.toRadians(TILT * (1 - progress));
        double scale = 1.05 - 0.05 * progress;
        double seen = (py - cy) / scale;                 // the tilt, run backwards
        double fromMiddle = seen * CAMERA / (CAMERA * Math.cos(angle) + seen * Math.sin(angle));
        double x = (px - cx) / (depth(fromMiddle, angle) * scale) + W / 2.0;
        double y = fromMiddle + H / 2.0;
        if (x < 20 || x > W - 20 || y < 20 || y > H - 20) return null;
        for (int i = 0; i < tiles.size(); i++) {
            double[] t = tiles.get(i);
            if (x >= t[0] && x <= t[0] + MiniDrink.WIDTH && y >= t[1] && y <= t[1] + MiniDrink.HEIGHT) {
                return tileItems.get(i);
            }
        }
        return null;
    }
}
