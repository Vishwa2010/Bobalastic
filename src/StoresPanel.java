import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;

/**
 * Find a store: search by name, city, state or zip code, and the map flies to the one picked.
 * Each store has a link to its menu.
 */
public class StoresPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final int LIST = 360;          // width of the list down the left
    private static final int LIST_TOP = 232;
    private static final int ROW = 66;
    private static final int MIDDLE_X = 730;      // screen point the camera looks at, right of the list
    private static final int MIDDLE_Y = 360;
    private static final double STREET = 0.42;    // pixels per metre when zoomed to one store

    private static final Rectangle FRAME = new Rectangle(LIST + 20, 90, Theme.WIDTH - LIST - 40, Theme.HEIGHT - 110);
    private StoreList list;
    private StoreMap streets = new StoreMap();
    private ArrayList<Store> results;
    private Store picked;
    private TextBox search = new TextBox("City, state, zip or store name", 24, 156, 312, 46, 30);
    private LinkButton clearLink = new LinkButton("Clear", 298, 205, Theme.RED, Theme.SMALL_BOLD);
    private BobaButton menuButton = new BobaButton("Order here", 416, 630, 150, 42);
    private LinkButton directionsLink = new LinkButton("Get directions", 586, 637, Theme.INK);
    private LinkButton copyLink = new LinkButton("", 414, 590, Theme.INK);
    private String copied = "";
    private static final Color PIN = new Color(0x3B, 0x82, 0xF6);
    private BobaButton zoomIn = new BobaButton("+", 1028, 104, 38, 38, Theme.WHITE, Theme.INK);
    private BobaButton zoomOut = new BobaButton("-", 1028, 148, 38, 38, Theme.WHITE, Theme.INK);
    private BobaButton allButton = new BobaButton("All stores", 948, 196, 118, 36, Theme.WHITE, Theme.INK);

    private double cameraX, cameraY, scale;       // what the map shows now
    // a flight: one smooth curve that backs out, travels and dives in without stopping
    private static final double RHO = 1.42;       // how much a long trip zooms out
    private static final double VIEW = 700;       // pixels of open map
    private boolean travelling;
    private double fromX, fromY, fromScale, toX, toY, toScale, path, turn, seconds;
    private long flightStart;
    private double zoomGoal;                      // where the wheel wants the zoom
    private Point zoomAt;                         // the point on screen that stays put while zooming
    private long pickedAt, shownAt, listedAt, arrivedAt;
    private Point dragFrom;
    private Point pressedOnMap;
    private double listScroll, listGoal;
    private long lastFrame;
    private BufferedImage sharp;                  // the view redrawn crisply once the camera stops
    private String sharpView = "";
    private String note = "";

    public StoresPanel(BobaApp app) {
        super(app);
        list = app.getStores();
        results = list.getAll();
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        search.clear();
        search.setFocused(true);
        results = list.getAll();
        picked = null;
        note = "";
        listScroll = listGoal = 0;
        cameraX = StoreMap.worldX(-102);
        cameraY = StoreMap.worldY(38.2);
        scale = 5300 * 0.8;                       // eases in to the full view
        shownAt = listedAt = lastFrame = System.nanoTime();
        fly(cameraX, cameraY, 5300);
    }

    // ---- camera ----

    private static double asinh(double v) {
        return Math.copySign(Math.log(Math.abs(v) + Math.sqrt(v * v + 1)), v);
    }

    /**
     * Plans a flight using van Wijk and Nuij's smooth zoom-and-pan curve, the one web maps use:
     * the zoom and the sideways movement change together, so there is no stop in the middle.
     */
    private void fly(double x, double y, double goal) {
        zoomGoal = 0;
        fromX = cameraX;
        fromY = cameraY;
        fromScale = scale;
        toX = x;
        toY = y;
        toScale = goal;
        MapTiles.prefetch(x, y, goal, Theme.WIDTH, Theme.HEIGHT);     // ready for the landing
        double w0 = VIEW / fromScale;
        double w1 = VIEW / toScale;
        double u1 = Math.hypot(toX - fromX, toY - fromY);
        if (u1 * Math.min(fromScale, toScale) < 1) {          // only the zoom changes
            turn = 0;
            path = Math.abs(Math.log(w1 / w0)) / RHO;
        } else {
            double r2 = RHO * RHO;
            double b0 = (w1 * w1 - w0 * w0 + r2 * r2 * u1 * u1) / (2 * w0 * r2 * u1);
            double b1 = (w1 * w1 - w0 * w0 - r2 * r2 * u1 * u1) / (2 * w1 * r2 * u1);
            turn = -asinh(b0);
            path = (-asinh(b1) - turn) / RHO;
        }
        seconds = Math.max(0.6, Math.min(2.6, 0.55 + path * 0.22));
        flightStart = System.nanoTime();
        travelling = true;
        repaint();
    }

    /** True while the camera is still moving. */
    public boolean isTravelling() {
        return travelling || zoomGoal > 0;
    }

    private void moveCamera(double step) {
        if (zoomGoal > 0) {                           // the wheel: ease, keeping the pointed spot still
            double worldX = cameraX + (zoomAt.x - MIDDLE_X) / scale;
            double worldY = cameraY + (zoomAt.y - MIDDLE_Y) / scale;
            scale = Math.exp(Math.log(scale) + (Math.log(zoomGoal) - Math.log(scale)) * step);
            if (Math.abs(Math.log(zoomGoal / scale)) < 0.01) {
                scale = zoomGoal;
                zoomGoal = 0;
                arrivedAt = System.nanoTime();
            }
            cameraX = worldX - (zoomAt.x - MIDDLE_X) / scale;
            cameraY = worldY - (zoomAt.y - MIDDLE_Y) / scale;
            keepMoving();
            return;
        }
        if (!travelling) return;
        double t = Math.min(1, (System.nanoTime() - flightStart) / 1e9 / seconds);
        double s = path * t * t * (3 - 2 * t);
        double w0 = VIEW / fromScale;
        double u1 = Math.hypot(toX - fromX, toY - fromY);
        double along = t;
        if (turn == 0 && u1 * Math.min(fromScale, toScale) < 1) {
            scale = path == 0 ? toScale : fromScale * Math.exp(Math.log(toScale / fromScale) * s / path);
        } else {
            double u = w0 / (RHO * RHO) * (Math.cosh(turn) * Math.tanh(RHO * s + turn) - Math.sinh(turn));
            along = u / u1;
            scale = VIEW / (w0 * Math.cosh(turn) / Math.cosh(RHO * s + turn));
        }
        cameraX = fromX + (toX - fromX) * along;
        cameraY = fromY + (toY - fromY) * along;
        if (t >= 1) {
            cameraX = toX;
            cameraY = toY;
            scale = toScale;
            travelling = false;
            arrivedAt = System.nanoTime();
        }
        keepMoving();
    }

    /** Picks a store and flies there. */
    private void pick(Store store) {
        picked = store;
        note = "";
        if (!MapTiles.isAvailable()) streets.prepare(store);                       // read its streets now, not mid-flight
        pickedAt = System.nanoTime();
        fly(StoreMap.worldX(store.getLongitude()), StoreMap.worldY(store.getLatitude()),
                StoreMap.scaleFor(STREET, store.getLatitude()));
        int row = results.indexOf(store);
        if (row >= 0) {                               // bring its row into view
            double top = row * ROW;
            if (top < listGoal) listGoal = top;
            if (top + ROW > listGoal + Theme.HEIGHT - LIST_TOP) listGoal = top + ROW - (Theme.HEIGHT - LIST_TOP);
        }
    }

    private void showAll() {
        picked = null;
        fly(StoreMap.worldX(-102), StoreMap.worldY(38.2), 5300);
    }

    private void zoomBy(double factor, Point at) {
        travelling = false;
        zoomGoal = Math.max(4500, Math.min(3e7, (zoomGoal > 0 ? zoomGoal : scale) * factor));
        zoomAt = at;
        repaint();
    }

    /** Where a store is on the screen right now. */
    public Point pinAt(Store store) {
        return new Point((int) Math.round(MIDDLE_X + (StoreMap.worldX(store.getLongitude()) - cameraX) * scale),
                (int) Math.round(MIDDLE_Y + (StoreMap.worldY(store.getLatitude()) - cameraY) * scale));
    }

    /** Pins closer together than a finger are joined into one numbered circle. */
    private ArrayList<ArrayList<Store>> groups() {
        ArrayList<ArrayList<Store>> groups = new ArrayList<ArrayList<Store>>();
        ArrayList<Point> centers = new ArrayList<Point>();
        boolean far = scale < 2e5;
        for (Store store : results) {
            Point at = pinAt(store);
            int into = -1;
            for (int i = 0; far && i < groups.size() && into < 0; i++) {
                if (centers.get(i).distance(at) < 30) into = i;
            }
            if (into < 0) {
                groups.add(new ArrayList<Store>());
                centers.add(at);
                into = groups.size() - 1;
            }
            groups.get(into).add(store);
        }
        return groups;
    }

    // ---- drawing ----

    /**
     * While moving, the map is drawn at normal resolution (a quarter of the pixels, so it keeps
     * up) with the same colors, then redrawn sharp once it stops.
     */
    private void drawMap(Graphics2D g) {
        double device = g.getTransform().getScaleX();       // 2 on a high resolution screen
        boolean moving = isTravelling() || dragFrom != null;
        double detail = moving ? 1 : device;
        String view = cameraX + " " + cameraY + " " + scale + " " + detail + " " + MapTiles.getVersion();
        if (!view.equals(sharpView)) {
            int w = (int) (Theme.WIDTH * detail);
            int h = (int) (Theme.HEIGHT * detail);
            if (sharp == null || sharp.getWidth() != w) sharp = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D map = sharp.createGraphics();
            map.scale(detail, detail);
            // the drawn map stands in only while no tile has ever loaded (no internet)
            if (!MapTiles.isAvailable()) {
                streets.draw(map, list.getAll(), cameraX, cameraY, scale, MIDDLE_X, MIDDLE_Y, moving);
                MapTiles.prefetch(cameraX, cameraY, scale, Theme.WIDTH, Theme.HEIGHT);
            } else {
                MapTiles.draw(map, cameraX, cameraY, scale, MIDDLE_X, MIDDLE_Y, Theme.WIDTH, Theme.HEIGHT);
                map.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                map.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                MapTiles.drawNames(map, cameraX, cameraY, scale, MIDDLE_X, MIDDLE_Y, FRAME);
            }
            map.dispose();
            sharpView = view;
        }
        Graphics2D screen = (Graphics2D) g.create();
        if (moving) {          // plain pixel doubling is many times faster than smoothing each frame
            screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
        screen.drawImage(sharp, 0, 0, Theme.WIDTH, Theme.HEIGHT, null);
        screen.dispose();
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.STORES);
        setContentHeight(Theme.HEIGHT);
        long now = System.nanoTime();
        double since = Math.min(0.033, (now - lastFrame) / 1e9);
        lastFrame = now;
        moveCamera(1 - Math.exp(-since * 11));
        scrollList(1 - Math.exp(-since * 14));
        drawMap(g);
        drawPins(g);
        drawFrame(g);
        drawControls(g);
        drawList(g);
    }

    /** Sets the map in a rounded, bordered card with a soft shadow. */
    private void drawFrame(Graphics2D g) {
        RoundRectangle2D card = new RoundRectangle2D.Double(FRAME.x, FRAME.y, FRAME.width, FRAME.height, 16, 16);
        Area around = new Area(new Rectangle(LIST, 70, Theme.WIDTH - LIST, Theme.HEIGHT - 70));
        around.subtract(new Area(card));
        g.setColor(Theme.WHITE);
        g.fill(around);
        Graphics2D shadow = (Graphics2D) g.create();
        shadow.clip(around);
        shadow.setColor(new Color(0, 0, 0, 7));
        for (int spread = 1; spread <= 6; spread++) {
            shadow.fillRoundRect(FRAME.x - spread, FRAME.y - spread + 2, FRAME.width + spread * 2,
                    FRAME.height + spread * 2, 16 + spread * 2, 16 + spread * 2);
        }
        shadow.dispose();
        g.setColor(new Color(0xE4, 0xE4, 0xE7));
        g.draw(card);
    }

    private void drawPins(Graphics2D g) {
        ArrayList<Rectangle> used = new ArrayList<Rectangle>();
        ArrayList<Tip> tips = new ArrayList<Tip>();
        double opened = (System.nanoTime() - shownAt) / 1e9;
        int order = 0;
        for (ArrayList<Store> group : groups()) {
            Point at = pinAt(group.get(0));
            if (at.x < LIST - 20 || at.x > Theme.WIDTH + 20 || at.y < 40 || at.y > Theme.HEIGHT + 20) continue;
            double drop = Math.max(0, Math.min(1, (opened - 0.25 - 0.035 * order++) / 0.45));
            if (drop < 1) keepMoving();
            if (drop == 0) continue;
            double back = drop - 1;
            double bounce = 1 + 2.7 * back * back * back + 1.7 * back * back;   // overshoots a little
            boolean over = isHover(new Rectangle(at.x - 14, at.y - 14, 28, 28)) && at.x > LIST;
            if (over) BobaButton.markPointerOver();
            boolean chosen = group.size() == 1 && group.get(0) == picked;
            double on = lift("pin" + group.get(0).getNumber(), over || chosen);
            int r = (int) Math.round((group.size() > 1 ? 14 + on * 2 : 8 + on * 5) * bounce);
            int y = at.y - (int) Math.round((1 - drop) * 60);
            g.setColor(new Color(0x10, 0x10, 0x14, 22));
            g.fillOval(at.x - r - 4, y - r - 1, r * 2 + 8, r * 2 + 8);
            g.fillOval(at.x - r - 3, y - r, r * 2 + 6, r * 2 + 6);
            g.setColor(Theme.WHITE);
            g.fillOval(at.x - r - 2, y - r - 2, r * 2 + 4, r * 2 + 4);
            g.setColor(PIN);
            g.fillOval(at.x - r, y - r, r * 2, r * 2);
            used.add(new Rectangle(at.x - r, y - r, r * 2, r * 2));
            if (group.size() > 1) {
                g.setColor(Theme.WHITE);
                g.setFont(Theme.SMALL_BOLD);
                String count = String.valueOf(group.size());
                g.drawString(count, at.x - g.getFontMetrics().stringWidth(count) / 2, y + 5);
            }
            double shown = lift("tip" + group.get(0).getNumber() + group.size(), over);
            if (shown > 0.02) {
                tips.add(new Tip(group.size() > 1 ? group.size() + " stores" : group.get(0).getName(),
                        at.x, y - r - 9, shown));
            }
        }
        if (!MapTiles.isAvailable() && !isTravelling() && dragFrom == null) {     // street names fade in once the map stops
            double fade = Math.min(1, (System.nanoTime() - arrivedAt) / 1e9 / 0.35);
            if (fade < 1) keepMoving();
            Rectangle open = new Rectangle(LIST + 6, HEADER + 6, Theme.WIDTH - LIST - 12,
                    (picked == null ? Theme.HEIGHT - 30 : 520) - HEADER);
            Graphics2D names = appear(g, fade, 0);
            streets.drawNames(names, list.getAll(), cameraX, cameraY, scale, MIDDLE_X, MIDDLE_Y, open, used);
            names.dispose();
        }
        for (Tip tip : tips) drawTip(g, tip);       // last, so they sit above everything
    }

    /** A small dark label above a pin, which fades and grows in. */
    private void drawTip(Graphics2D g, Tip tip) {
        Graphics2D t = appear(g, tip.shown, 0);
        t.translate(tip.x, tip.bottom);
        double grow = 0.9 + 0.1 * tip.shown;
        t.scale(grow, grow);
        t.setFont(Theme.SMALL_BOLD);
        int width = t.getFontMetrics().stringWidth(tip.text) + 18;
        t.setColor(Theme.INK);
        t.fillRoundRect(-width / 2, -24, width, 24, 8, 8);
        t.setColor(Theme.WHITE);
        t.drawString(tip.text, -width / 2 + 9, -8);
        t.dispose();
    }

    /** What a tooltip says and where it goes. */
    private static class Tip {
        private String text;
        private int x, bottom;
        private double shown;

        private Tip(String text, int x, int bottom, double shown) {
            this.text = text;
            this.x = x;
            this.bottom = bottom;
            this.shown = shown;
        }
    }

    /** Zoom buttons, the card for the picked store, and the map credit. */
    private void drawControls(Graphics2D g) {
        zoomIn.draw(g);
        zoomOut.draw(g);
        allButton.draw(g);

        boolean showCard = picked != null;
        menuButton.setVisible(showCard);
        copyLink.setVisible(showCard);
        directionsLink.setVisible(showCard);
        if (showCard) {
            double t = Math.min(1, (System.nanoTime() - pickedAt) / 1e9 / 0.5);
            double in = 1 - Math.pow(1 - t, 3);       // slides up each time a store is picked
            if (t < 1) keepMoving();
            Graphics2D card = appear(g, in, 70);
            Theme.card(card, 396, 524, 430, 162);
            card.setColor(Theme.INK);
            card.setFont(Theme.HEADING);
            card.drawString(picked.getTitle(), 416, 556);
            card.setFont(Theme.BODY);
            card.setColor(Theme.INK_SOFT);
            card.drawString(fit(card, picked.getStreet() + ", " + picked.getCityLine(), 392), 416, 582);
            copyLink.setLabel(picked.getPhone() + (picked.getPhone().equals(copied) ? "  \u00b7  Copied" : "  \u00b7  Copy number"));
            copyLink.draw(card);
            menuButton.draw(card);
            directionsLink.draw(card);
            if (note.length() > 0) {
                card.setFont(Theme.SMALL_BOLD);
                card.setColor(Theme.TOMATO);
                card.drawString(note, 706, 656);
            }
            card.dispose();
        }

        g.setFont(Theme.SMALL);
        String credit = "\u00a9 OpenStreetMap contributors, \u00a9 OpenMapTiles, OpenFreeMap";
        int width = g.getFontMetrics().stringWidth(credit) + 16;
        int x = FRAME.x + FRAME.width - width - 8, y = FRAME.y + FRAME.height - 28;
        g.setColor(new Color(255, 255, 255, 225));
        g.fillRoundRect(x, y, width, 20, 20, 20);
        g.setColor(Theme.INK_SOFT);
        g.drawString(credit, x + 8, y + 14);
    }

    private double maxListScroll() {
        return Math.max(0, results.size() * ROW - (Theme.HEIGHT - LIST_TOP));
    }

    private void scrollList(double step) {
        listGoal = Math.max(0, Math.min(maxListScroll(), listGoal));
        listScroll += (listGoal - listScroll) * step;
        if (Math.abs(listGoal - listScroll) > 0.5) keepMoving();
        else listScroll = listGoal;
    }

    private void drawList(Graphics2D g) {
        g.setColor(Theme.WHITE);
        g.fillRect(0, 0, LIST, Theme.HEIGHT);

        Graphics2D rows = (Graphics2D) g.create();
        rows.clipRect(0, LIST_TOP, LIST, Theme.HEIGHT - LIST_TOP);
        for (int i = 0; i < results.size(); i++) {
            int y = LIST_TOP + i * ROW - (int) Math.round(listScroll);
            if (y + ROW < LIST_TOP || y > Theme.HEIGHT) continue;
            Store store = results.get(i);
            boolean over = isHover(new Rectangle(0, Math.max(y, LIST_TOP), LIST, ROW));
            if (over) BobaButton.markPointerOver();
            if (store == picked || over) {
                rows.setColor(Theme.MIST);
                rows.fillRect(0, y, LIST, ROW);
            }
            if (store == picked) {
                rows.setColor(Theme.RED);
                rows.fillRect(0, y, 4, ROW);
            }
            // rows slide in from the left, one after another
            double t = Math.max(0, Math.min(1, ((System.nanoTime() - listedAt) / 1e9 - 0.03 * Math.min(i, 9)) / 0.35));
            if (t < 1) keepMoving();
            Graphics2D words = (Graphics2D) rows.create();
            words.translate(-(1 - t) * (1 - t) * 80 + lift("row" + store.getNumber(), over) * 6, 0);
            rows.setColor(Theme.INK);
            words.setColor(Theme.INK);
            words.setFont(Theme.BODY_BOLD);
            words.drawString(store.getTitle(), 24, y + 27);
            words.setFont(Theme.SMALL);
            words.setColor(Theme.MUTED);
            words.drawString(fit(words, store.getStreet() + ", " + store.getCity() + ", " + store.getState(), 318),
                    24, y + 48);
            words.dispose();
            rows.setColor(Theme.LINE);
            rows.fillRect(24, y + ROW - 1, LIST - 24, 1);
        }
        if (results.isEmpty()) {
            rows.setFont(Theme.BODY);
            rows.setColor(Theme.INK_SOFT);
            drawWrapped(rows, "No stores match that. Try a city, a state or a zip code.", 24, LIST_TOP + 34, 300, 21);
        }
        rows.dispose();

        g.setColor(Theme.LINE);
        g.fillRect(0, LIST_TOP - 1, LIST, 1);
        g.fillRect(LIST, 0, 1, Theme.HEIGHT);
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Choose a location", 24, 132);
        search.draw(g);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(results.size() + (results.size() == 1 ? " store" : " stores"), 24, 222);
        clearLink.setVisible(search.getText().length() > 0);
        clearLink.draw(g);
    }

    // ---- input ----

    /** Filters the list as you type. */
    private void searchChanged() {
        results = list.search(search.getText());
        listedAt = System.nanoTime();
        listScroll = listGoal = 0;
        if (picked != null && !results.contains(picked)) picked = null;
        repaint();
    }

    /** Enter: go to the first match, or show the area that holds them all. */
    private void goToResults() {
        if (results.isEmpty()) return;
        double left = 1, right = 0, top = 1, bottom = 0;
        for (Store s : results) {
            left = Math.min(left, StoreMap.worldX(s.getLongitude()));
            right = Math.max(right, StoreMap.worldX(s.getLongitude()));
            top = Math.min(top, StoreMap.worldY(s.getLatitude()));
            bottom = Math.max(bottom, StoreMap.worldY(s.getLatitude()));
        }
        Store first = results.get(0);
        double fit = Math.min(620 / Math.max(1e-9, right - left), 520 / Math.max(1e-9, bottom - top));
        if (results.size() == 1 || fit > StoreMap.scaleFor(STREET, first.getLatitude())) {
            pick(first);
        } else {
            picked = null;
            fly((left + right) / 2, (top + bottom) / 2, fit);
        }
    }

    private void openDirections() {
        try {
            Desktop.getDesktop().browse(URI.create(picked.directionsUrl()));
        } catch (IOException | UnsupportedOperationException e) {
            note = "Could not open the browser.";
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (handleHeaderClick(e.getX(), e.getY())) return;
        int x = e.getX();
        int y = pageY(e);
        if (x <= LIST) {
            if (clearLink.contains(x, y)) {
                search.clear();
                searchChanged();
                showAll();
            } else if (y >= LIST_TOP) {
                int row = (int) ((y - LIST_TOP + listScroll) / ROW);
                if (row < results.size()) pick(results.get(row));
            }
        } else if (zoomIn.contains(x, y)) {
            zoomBy(2, new Point(MIDDLE_X, MIDDLE_Y));
        } else if (zoomOut.contains(x, y)) {
            zoomBy(0.5, new Point(MIDDLE_X, MIDDLE_Y));
        } else if (allButton.contains(x, y)) {
            showAll();
        } else if (menuButton.contains(x, y)) {
            app.setStore(picked);
            app.show(app.getCart().isEmpty() ? BobaApp.MENU : BobaApp.CHECKOUT);
            return;
        } else if (copyLink.contains(x, y)) {
            copied = picked.getPhone();
            copy(copied);
        } else if (directionsLink.contains(x, y)) {
            openDirections();
        } else if (picked == null || !new Rectangle(396, 524, 430, 162).contains(x, y)) {
            for (ArrayList<Store> group : groups()) {
                if (pinAt(group.get(0)).distance(x, y) > 16) continue;
                if (group.size() == 1) {
                    pick(group.get(0));
                } else {                              // a numbered circle: move in until it splits up
                    fly(StoreMap.worldX(group.get(0).getLongitude()),
                            StoreMap.worldY(group.get(0).getLatitude()), scale * 5);
                }
                break;
            }
        }
        repaint();
    }

    /** The wheel scrolls the list, or zooms when the mouse is over the map. */
    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        if (e.getX() <= LIST) {
            listGoal = Math.max(0, Math.min(maxListScroll(), listGoal + e.getPreciseWheelRotation() * 56));
        } else {
            zoomBy(Math.exp(-e.getPreciseWheelRotation() * 0.22), e.getPoint());
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        dragFrom = null;
        pressedOnMap = e.getX() > LIST && e.getY() > HEADER ? e.getPoint() : null;
    }

    /** Dragging slides the map. */
    @Override
    public void mouseDragged(MouseEvent e) {
        super.mouseDragged(e);
        if (pressedOnMap == null) return;
        if (dragFrom == null) {
            if (pressedOnMap.distance(e.getPoint()) < 5) return;
            dragFrom = pressedOnMap;
            travelling = false;
            zoomGoal = 0;
        }
        cameraX -= (e.getX() - dragFrom.x) / scale;
        cameraY -= (e.getY() - dragFrom.y) / scale;
        dragFrom = e.getPoint();
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (dragFrom != null) arrivedAt = System.nanoTime();
        dragFrom = null;
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    /** Enter searches, up and down step through the list, Escape starts over. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) {
            goToResults();
        } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
            search.clear();
            searchChanged();
            showAll();
        } else if ((e.getKeyCode() == KeyEvent.VK_DOWN || e.getKeyCode() == KeyEvent.VK_UP) && !results.isEmpty()) {
            int row = results.indexOf(picked) + (e.getKeyCode() == KeyEvent.VK_DOWN ? 1 : -1);
            pick(results.get(Math.max(0, Math.min(results.size() - 1, row))));
        } else {
            String before = search.getText();
            search.keyPressed(e);
            if (!before.equals(search.getText())) searchChanged();
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        String before = search.getText();
        search.keyTyped(e);
        if (!before.equals(search.getText())) searchChanged();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
