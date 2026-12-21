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
 * The drinks are kept in a circular doubly linked list: the last drink's next is the first drink and
 * the first drink's previous is the last, so turning the ring is just following next or previous.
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

    /** One drink on the ring. */
    private static class Node {
        private final int index;                     // its spot around the ring, 0 for the first drink
        private final MenuItem item;
        private final String[] headline;
        private final Color accent;
        private double x, y, radius;                 // where its plate was last drawn
        private Node next;
        private Node previous;

        private Node(int index, MenuItem item, String[] headline, Color accent) {
            this.index = index;
            this.item = item;
            this.headline = headline;
            this.accent = accent;
        }
    }

    private Node head;                               // the first drink; the ring has no real end
    private Node front;                              // the drink in front
    private int size;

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
            add(new Node(size, item, FEATURED[i], ACCENTS[i]));
        }
        front = head;
    }

    /** Adds a drink just before the head, which is the end of the ring, and ties it back to the head. */
    private void add(Node node) {
        if (head == null) {
            node.next = node;
            node.previous = node;
            head = node;
        } else {
            Node last = head.previous;
            node.previous = last;
            node.next = head;
            last.next = node;
            head.previous = node;
        }
        size++;
    }

    public boolean isEmpty() {
        return head == null;
    }

    private Node nodeAt(int index) {
        Node node = head;
        for (int i = 0; i < index; i++) node = node.next;
        return node;
    }

    public MenuItem getSelected() {
        return isEmpty() ? null : front.item;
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
        for (int i = 0; i < Math.abs(steps); i++) front = steps > 0 ? front.next : front.previous;
        idle = 0;
        textAge = 0;
    }

    /** How far drink i is from the front, going the shorter way around the ring. */
    private double offset(Node node) {
        int n = size;
        double d = (node.index - position) % n;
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
        Node from = nodeAt(Math.floorMod(low, size));
        return BobaButton.mix(from.accent, from.next.accent, position - low);
    }

    private void drawBackground(Graphics2D g) {
        g.setColor(color());
        g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
    }

    private void drawPlates(Graphics2D g) {
        // farthest first, so the front drink is drawn on top
        ArrayList<Node> order = new ArrayList<Node>();
        Node node = head;
        do {
            int at = 0;
            while (at < order.size() && Math.abs(offset(order.get(at))) >= Math.abs(offset(node))) at++;
            order.add(at, node);
            node = node.next;
        } while (node != head);
        for (Node drink : order) {
            double d = offset(drink);
            double far = Math.abs(d);
            double angle = Math.toRadians(far < 1 ? 42 * far : 42 + 28 * (far - 1));
            double x = RING_X - RING * Math.cos(angle);
            double y = RING_Y + RING * Math.sin(angle) * Math.signum(d);
            double r = far < 1 ? 188 - 126 * far : 62 - 16 * (far - 1);
            drink.x = x;
            drink.y = y;
            drink.radius = r;
            drawPlate(g, drink, x, y, r, Math.max(0, 1 - far), d);
        }
    }

    private void drawPlate(Graphics2D g, Node drink, double x, double y, double r, double front, double d) {
        g.setColor(new Color(0x10, 0x10, 0x14, 6));
        for (int s = 1; s <= 7; s++) {
            double grow = r + s * (1 + r / 60);
            g.fill(new Ellipse2D.Double(x - grow, y - grow + r / 14, grow * 2, grow * 2));
        }
        g.setColor(Theme.WHITE);
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setColor(BobaButton.mix(drink.accent, Color.WHITE, 0.45));
        double inner = r * 0.86;
        g.fill(new Ellipse2D.Double(x - inner, y - inner, inner * 2, inner * 2));

        double height = r * (2.05 + 0.4 * front);
        BufferedImage photo = ImageStore.sized(ImageStore.forItem(drink.item), height * 2);
        double scale = height / photo.getHeight();
        double width = photo.getWidth() * scale;
        double bob = Math.sin(clock * 1.7 + drink.index * 1.3) * r * 0.025;
        double lean = d * 0.09 + Math.sin(clock * 1.1 + drink.index) * 0.012;
        AffineTransform place = AffineTransform.getTranslateInstance(x, y + bob);
        place.rotate(lean);
        place.translate(-width / 2, -height / 2);
        place.scale(scale, scale);
        g.drawImage(photo, place, null);
    }

    private void drawText(Graphics2D g) {
        MenuItem item = front.item;
        double t = Math.min(1, textAge / 0.45);
        double ease = 1 - Math.pow(1 - t, 3);
        Graphics2D text = (Graphics2D) g.create();
        text.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) ease));
        text.translate(0, (1 - ease) * 18);

        text.setColor(Theme.WHITE);
        text.setFont(Theme.TITLE.deriveFont(38f));
        text.drawString(front.headline[1], 66, 204);
        String big = front.headline[2];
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
        if (isEmpty()) return;
        Node node = head;
        do {
            boolean on = node == front;
            g.setColor(on ? Theme.WHITE : new Color(255, 255, 255, 100));
            g.fillRoundRect(x, y, on ? 24 : 8, 8, 8, 8);
            x += on ? 34 : 18;
            node = node.next;
        } while (node != head);
    }

    /** True if this page point is on any of the drinks. */
    public boolean contains(int px, int py) {
        return drinkAt(px, py) != null;
    }

    private Node drinkAt(int px, int py) {
        if (isEmpty()) return null;
        Node found = null;
        Node node = head;
        do {
            if (Math.hypot(px - node.x, py - node.y) <= node.radius) {
                if (found == null || node.radius > found.radius) found = node;
            }
            node = node.next;
        } while (node != head);
        return found;
    }

    /** Returns true if the front drink was clicked. A click on a side drink brings it to the front. */
    public boolean click(int px, int py) {
        Node hit = drinkAt(px, py);
        if (hit == null) return false;
        if (hit == front) return true;
        int n = size;
        int steps = Math.floorMod(hit.index - front.index, n);
        turn(steps > n / 2 ? steps - n : steps);
        return false;
    }
}
