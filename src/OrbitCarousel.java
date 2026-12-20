import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

/**
 * The top of the home page: one featured drink up front with the others circling it on an orbit.
 * The background takes on the front drink's color. It moves based on elapsed time inside draw,
 * so the home page's Timer is what drives it.
 */
public class OrbitCarousel {
    /** Menu item name, then the two headline lines. */
    private static final String[][] FEATURED = {
            {"Brown Sugar Milk Tea", "Brown sugar", "Milk tea"},
            {"Strawberry Chamoy", "Strawberry", "Chamoy"},
            {"Mango Chamoy", "Mango", "Chamoy"},
            {"Iced Creamy Tea", "Iced", "Creamy tea"},
            {"Hot Drink", "Hot", "Drink"}};
    private static final Color[] ACCENTS = {Theme.RED, new Color(0xB3, 0x0F, 0x5C), new Color(0xC2, 0x57, 0x00),
            new Color(0x0D, 0x5C, 0x75), new Color(0x17, 0x6B, 0x42)};

    private static final double AUTO_TURN = 4.5;     // seconds before it moves on by itself
    private static final double RING_X = 1090;
    private static final double RING_Y = 404;
    private static final double RING = 380;

    private ArrayList<MenuItem> items = new ArrayList<MenuItem>();
    private ArrayList<String[]> headlines = new ArrayList<String[]>();
    private ArrayList<Color> accents = new ArrayList<Color>();
    private double[][] places;                       // x, y, radius of each plate as last drawn

    private int target;                              // which drink should be in front
    private double position;                         // where the ring is now, easing toward target
    private double idle;
    private double clock;
    private double textAge;
    private long lastFrame;

    public OrbitCarousel(MenuManager menu) {
        for (int i = 0; i < FEATURED.length; i++) {
            MenuItem item = menu.find(FEATURED[i][0]);
            if (item == null) continue;              // the business can remove items
            items.add(item);
            headlines.add(FEATURED[i]);
            accents.add(ACCENTS[i]);
        }
        places = new double[items.size()][3];
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    private int selectedIndex() {
        return Math.floorMod(target, items.size());
    }

    public MenuItem getSelected() {
        return isEmpty() ? null : items.get(selectedIndex());
    }

    public void next() {
        turn(1);
    }

    public void previous() {
        turn(-1);
    }

    private void turn(int steps) {
        if (isEmpty() || steps == 0) return;
        target += steps;
        idle = 0;
        textAge = 0;
    }

    /** How far drink i is from the front, going the shorter way around the ring. */
    private double offset(int i) {
        int n = items.size();
        double d = (i - position) % n;
        if (d < -n / 2.0) d += n;
        if (d >= n / 2.0) d -= n;
        return d;
    }

    private void step(boolean paused) {
        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0 : Math.min(0.05, (now - lastFrame) / 1e9);
        lastFrame = now;
        clock += seconds;
        textAge += seconds;
        idle = paused ? 0 : idle + seconds;
        if (idle > AUTO_TURN) next();
        position += (target - position) * (1 - Math.exp(-seconds * 6.5));
        if (Math.abs(target - position) < 0.001) position = target;
    }

    public void draw(Graphics2D g, boolean paused) {
        if (isEmpty()) return;
        step(paused);
        drawBackground(g);
        drawPlates(g);
        drawText(g);
    }

    /** The background color right now, part way between two drinks while the ring turns. */
    public Color color() {
        if (isEmpty()) return Theme.RED;
        int low = (int) Math.floor(position);
        int n = items.size();
        return BobaButton.mix(accents.get(Math.floorMod(low, n)), accents.get(Math.floorMod(low + 1, n)),
                position - low);
    }

    private void drawBackground(Graphics2D g) {
        g.setColor(color());
        g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
    }

    private void drawPlates(Graphics2D g) {
        // farthest first, so the front drink is drawn on top
        ArrayList<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < items.size(); i++) {
            int at = 0;
            while (at < order.size() && Math.abs(offset(order.get(at))) >= Math.abs(offset(i))) at++;
            order.add(at, i);
        }
        for (int i : order) {
            double d = offset(i);
            double far = Math.abs(d);
            double angle = Math.toRadians(far < 1 ? 42 * far : 42 + 28 * (far - 1));
            double x = RING_X - RING * Math.cos(angle);
            double y = RING_Y + RING * Math.sin(angle) * Math.signum(d);
            double r = far < 1 ? 188 - 126 * far : 62 - 16 * (far - 1);
            places[i][0] = x;
            places[i][1] = y;
            places[i][2] = r;
            drawPlate(g, i, x, y, r, Math.max(0, 1 - far), d);
        }
    }

    private void drawPlate(Graphics2D g, int i, double x, double y, double r, double front, double d) {
        g.setColor(new Color(0x10, 0x10, 0x14, 6));
        for (int s = 1; s <= 7; s++) {
            double grow = r + s * (1 + r / 60);
            g.fill(new Ellipse2D.Double(x - grow, y - grow + r / 14, grow * 2, grow * 2));
        }
        g.setColor(Theme.WHITE);
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setColor(BobaButton.mix(accents.get(i), Color.WHITE, 0.45));
        double inner = r * 0.86;
        g.fill(new Ellipse2D.Double(x - inner, y - inner, inner * 2, inner * 2));

        double height = r * (2.05 + 0.4 * front);
        BufferedImage photo = ImageStore.sized(ImageStore.forItem(items.get(i)), height * 2);
        double scale = height / photo.getHeight();
        double width = photo.getWidth() * scale;
        double bob = Math.sin(clock * 1.7 + i * 1.3) * r * 0.025;
        double lean = d * 0.09 + Math.sin(clock * 1.1 + i) * 0.012;
        AffineTransform place = AffineTransform.getTranslateInstance(x, y + bob);
        place.rotate(lean);
        place.translate(-width / 2, -height / 2);
        place.scale(scale, scale);
        g.drawImage(photo, place, null);
    }

    private void drawText(Graphics2D g) {
        int i = selectedIndex();
        MenuItem item = items.get(i);
        double t = Math.min(1, textAge / 0.45);
        double ease = 1 - Math.pow(1 - t, 3);
        Graphics2D text = (Graphics2D) g.create();
        text.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) ease));
        text.translate(0, (1 - ease) * 18);

        text.setColor(Theme.WHITE);
        text.setFont(Theme.TITLE.deriveFont(38f));
        text.drawString(headlines.get(i)[1], 66, 204);
        String big = headlines.get(i)[2];
        float size = 84f;
        text.setFont(Theme.HERO.deriveFont(size));
        while (size > 40 && text.getFontMetrics().stringWidth(big) > 440) {
            size -= 2;
            text.setFont(Theme.HERO.deriveFont(size));
        }
        text.drawString(big, 62, 286);

        text.setFont(Theme.LEAD);
        text.setColor(new Color(255, 255, 255, 225));
        BasePanel.drawWrapped(text, item.getDescription(), 66, 334, 390, 28);

        text.setColor(Theme.WHITE);
        text.setFont(Theme.TITLE);
        String price = FileHelper.money(item.getPrice());
        text.drawString(price, 66, 450);
        String note = item.isOutOfStock() ? "Out of stock" : item.isLimitedEdition() ? "Limited edition"
                : item.getStock() <= 5 ? item.getStock() + " left today" : "";
        int after = 66 + text.getFontMetrics().stringWidth(price) + 18;
        text.setFont(Theme.BODY_BOLD);
        text.drawString(note, after, 449);
        text.dispose();
    }

    /** One dot per drink; the front one is a longer pill. */
    public void drawDots(Graphics2D g, int x, int y) {
        for (int i = 0; i < items.size(); i++) {
            boolean on = i == selectedIndex();
            g.setColor(on ? Theme.WHITE : new Color(255, 255, 255, 100));
            g.fillRoundRect(x, y, on ? 24 : 8, 8, 8, 8);
            x += on ? 34 : 18;
        }
    }

    /** True if this page point is on any of the drinks. */
    public boolean contains(int px, int py) {
        return drinkAt(px, py) >= 0;
    }

    private int drinkAt(int px, int py) {
        int found = -1;
        for (int i = 0; i < items.size(); i++) {
            if (Math.hypot(px - places[i][0], py - places[i][1]) <= places[i][2]) {
                if (found < 0 || places[i][2] > places[found][2]) found = i;
            }
        }
        return found;
    }

    /** Returns true if the front drink was clicked. A click on a side drink brings it to the front. */
    public boolean click(int px, int py) {
        int hit = drinkAt(px, py);
        if (hit < 0) return false;
        if (hit == selectedIndex()) return true;
        int n = items.size();
        int steps = Math.floorMod(hit - selectedIndex(), n);
        turn(steps > n / 2 ? steps - n : steps);
        return false;
    }
}
