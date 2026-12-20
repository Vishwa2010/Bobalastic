import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Scanner;

/**
 * The map behind the store finder. Zoomed out it shows state outlines (Natural Earth);
 * zoomed in it shows the real streets around each store (OpenStreetMap contributors).
 *
 * Positions are "world" units: the whole globe is 1 across, the way web maps measure it.
 * The camera is a world position in the middle of the view and a scale in pixels per world unit.
 */
public class StoreMap {
    private static final double UNIT = 3;                    // metres for each number in a street file
    private static final double AROUND_EARTH = 40075016;
    private static final Color LAND = new Color(0xF3, 0xF3, 0xF1);
    private static final Color OUTSIDE = new Color(0xD4, 0xDA, 0xDC);
    private static final Color EDGE = new Color(0xCF, 0xD0, 0xCC);
    private static final String[] ROADS = {"R", "S", "P", "M"};
    private static final float[] WIDTHS = {3.4f, 5.6f, 7f, 8f};
    private static final Color[] ROAD_COLORS = {Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE};

    /** Where a street name could go. */
    private static class Label {
        String name;
        double x, y, angle, length;
        int rank;
    }

    /** The streets around one store, measured from the store. */
    private static class Area {
        Path2D water = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D parks = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D[] roads = {new Path2D.Double(), new Path2D.Double(), new Path2D.Double(), new Path2D.Double()};
        ArrayList<Label> labels = new ArrayList<Label>();
    }

    private HashMap<String, Area> areas = new HashMap<String, Area>();
    private Path2D states = new Path2D.Double();             // in world units times 1000
    // highways and rivers around Portland and Salem, for the zoom levels between states and streets
    private Path2D rivers = new Path2D.Double(Path2D.WIND_NON_ZERO);
    private Path2D highways = new Path2D.Double();
    private Path2D mainRoads = new Path2D.Double();
    private double metroLat, metroLon, metroUnit;

    public StoreMap() {
        try (InputStream in = StoreMap.class.getResourceAsStream("/Images/map/states.txt")) {
            Scanner lines = new Scanner(in, "UTF-8");
            while (lines.hasNextLine()) {
                String line = lines.nextLine();
                if (line.startsWith("#")) continue;
                String[] points = line.substring(line.indexOf('|') + 1).split(" ");
                for (int i = 0; i < points.length; i++) {
                    String[] p = points[i].split(",");
                    double x = worldX(Double.parseDouble(p[0])) * 1000;
                    double y = worldY(Double.parseDouble(p[1])) * 1000;
                    if (i == 0) states.moveTo(x, y);
                    else states.lineTo(x, y);
                }
                states.closePath();
            }
        } catch (Exception e) {
            System.out.println("Could not read the state outlines: " + e.getMessage());
        }
        readMetro();
    }

    private void readMetro() {
        try (InputStream in = StoreMap.class.getResourceAsStream("/Images/map/metro.txt")) {
            Scanner lines = new Scanner(in, "UTF-8");
            String[] first = lines.nextLine().split(" ");
            metroLat = Double.parseDouble(first[1]);
            metroLon = Double.parseDouble(first[2]);
            metroUnit = Double.parseDouble(first[3]);
            while (lines.hasNextLine()) {
                String line = lines.nextLine();
                Path2D shape = line.startsWith("W") ? rivers : line.startsWith("M") ? highways : mainRoads;
                String[] points = line.substring(2).split(" ");
                for (int i = 0; i < points.length; i++) {
                    int comma = points[i].indexOf(',');
                    double x = Integer.parseInt(points[i].substring(0, comma));
                    double y = Integer.parseInt(points[i].substring(comma + 1));
                    if (i == 0) shape.moveTo(x, y);
                    else shape.lineTo(x, y);
                }
            }
        } catch (Exception e) {
            System.out.println("Could not read the area map: " + e.getMessage());
        }
    }

    private void drawMetro(Graphics2D page, double cx, double cy, double scale, double middleX, double middleY) {
        double each = pixelsPerMetre(scale, metroLat) * metroUnit;
        if (each < 0.012 || each > 2.5) return;              // too far out, or the streets have taken over
        Graphics2D g = (Graphics2D) page.create();
        g.translate(middleX + (worldX(metroLon) - cx) * scale, middleY + (worldY(metroLat) - cy) * scale);
        g.scale(each, each);
        g.setColor(new Color(0xD4, 0xDA, 0xDC));
        g.fill(rivers);
        g.setColor(new Color(0xD6, 0xD6, 0xD2));
        g.setStroke(new BasicStroke((float) (2.2 / each), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(mainRoads);
        g.setColor(new Color(0xC4, 0xC4, 0xC0));
        g.setStroke(new BasicStroke((float) (3 / each), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(highways);
        g.dispose();
    }

    public static double worldX(double longitude) {
        return (longitude + 180) / 360;
    }

    public static double worldY(double latitude) {
        double r = Math.toRadians(latitude);
        return (1 - Math.log(Math.tan(r) + 1 / Math.cos(r)) / Math.PI) / 2;
    }

    /** How many screen pixels one metre takes up near this latitude. */
    public static double pixelsPerMetre(double scale, double latitude) {
        return scale / (AROUND_EARTH * Math.cos(Math.toRadians(latitude)));
    }

    /** The scale that gives this many pixels per metre. */
    public static double scaleFor(double pixelsPerMetre, double latitude) {
        return pixelsPerMetre * AROUND_EARTH * Math.cos(Math.toRadians(latitude));
    }

    /** The streets for a store, read the first time they are needed. */
    private Area area(Store store) {
        Area area = areas.get(store.getNumber());
        if (area != null) return area;
        area = new Area();
        areas.put(store.getNumber(), area);
        try (InputStream in = StoreMap.class.getResourceAsStream("/Images/map/tiles/" + store.getNumber() + ".txt")) {
            Scanner lines = new Scanner(in, "UTF-8");
            while (lines.hasNextLine()) {
                String[] parts = lines.nextLine().split("\\|", -1);
                int road = "RSPM".indexOf(parts[0]);
                Path2D shape = parts[0].equals("W") ? area.water : parts[0].equals("G") ? area.parks : area.roads[road];
                double fromX = 0, fromY = 0, best = 0;
                Label label = new Label();
                String[] points = parts[2].split(" ");
                for (int i = 0; i < points.length; i++) {
                    int comma = points[i].indexOf(',');
                    double x = Integer.parseInt(points[i].substring(0, comma));
                    double y = Integer.parseInt(points[i].substring(comma + 1));
                    if (i == 0) {
                        shape.moveTo(x, y);
                    } else {
                        shape.lineTo(x, y);
                        double length = Math.hypot(x - fromX, y - fromY);
                        if (length > best) {                 // the name goes on the longest straight piece
                            best = length;
                            label.x = (x + fromX) / 2;
                            label.y = (y + fromY) / 2;
                            label.angle = Math.atan2(y - fromY, x - fromX);
                        }
                    }
                    fromX = x;
                    fromY = y;
                }
                if (parts[1].length() > 0 && best > 15) {
                    label.name = parts[1].replace("Southeast ", "SE ").replace("Northeast ", "NE ")
                            .replace("Southwest ", "SW ").replace("Northwest ", "NW ")
                            .replace("Boulevard", "Blvd").replace("Avenue", "Ave").replace("Street", "St");
                    label.length = best;
                    label.rank = road;
                    area.labels.add(label);
                }
            }
        } catch (Exception e) {
            System.out.println("No street map for store " + store.getNumber());
        }
        Collections.sort(area.labels, new Comparator<Label>() {
            @Override
            public int compare(Label a, Label b) {
                return a.rank != b.rank ? b.rank - a.rank : Double.compare(b.length, a.length);
            }
        });
        return area;
    }

    /** Reads a store's streets ahead of time, so a flight doesn't stall on the way. */
    public void prepare(Store store) {
        area(store);
    }

    /** Stores whose streets would show in this view. */
    private ArrayList<Store> inView(ArrayList<Store> stores, double cx, double cy, double scale,
            double middleX, double middleY) {
        ArrayList<Store> seen = new ArrayList<Store>();
        for (Store s : stores) {
            double ppm = pixelsPerMetre(scale, s.getLatitude());
            if (ppm < 0.04) continue;                        // too far out for streets to mean anything
            double x = middleX + (worldX(s.getLongitude()) - cx) * scale;
            double y = middleY + (worldY(s.getLatitude()) - cy) * scale;
            double reach = 2100 * ppm;
            if (x + reach > 0 && x - reach < Theme.WIDTH && y + reach > 0 && y - reach < Theme.HEIGHT) seen.add(s);
        }
        return seen;
    }

    /** Draws land, water and streets. quick uses simpler line ends and fewer outlines while the map is moving. */
    public void draw(Graphics2D page, ArrayList<Store> stores, double cx, double cy, double scale,
            double middleX, double middleY, boolean quick) {
        Graphics2D g = (Graphics2D) page.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (scale < 1.5e6) {
            g.setColor(OUTSIDE);
            g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
            AffineTransform place = AffineTransform.getTranslateInstance(middleX - cx * scale, middleY - cy * scale);
            place.scale(scale / 1000, scale / 1000);
            java.awt.Shape land = place.createTransformedShape(states);
            g.setColor(LAND);
            g.fill(land);
            g.setColor(new Color(0xC6, 0xC8, 0xC6));
            g.draw(land);
        } else {
            g.setColor(LAND);
            g.fillRect(0, 0, Theme.WIDTH, Theme.HEIGHT);
        }

        drawMetro(g, cx, cy, scale, middleX, middleY);
        ArrayList<Store> seen = inView(stores, cx, cy, scale, middleX, middleY);
        // one layer at a time across every area, so neighbouring areas don't cover each other
        for (int layer = 0; layer < 2 + ROADS.length; layer++) {
            for (Store s : seen) {
                Area area = area(s);
                double ppm = pixelsPerMetre(scale, s.getLatitude());
                double each = ppm * UNIT;
                Graphics2D a = (Graphics2D) g.create();
                float there = (float) Math.max(0.05, Math.min(1, (ppm - 0.04) / 0.07));
                if (there < 1) {
                    a.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, there));
                }
                a.translate(middleX + (worldX(s.getLongitude()) - cx) * scale,
                        middleY + (worldY(s.getLatitude()) - cy) * scale);
                a.scale(each, each);
                if (layer == 0) {
                    a.setColor(new Color(0xE4, 0xE9, 0xE1));
                    a.fill(area.parks);
                } else if (layer == 1) {
                    a.setColor(new Color(0xD4, 0xDA, 0xDC));
                    a.fill(area.water);
                } else {
                    int i = layer - 2;
                    double width = WIDTHS[i] * Math.min(1.4, Math.sqrt(ppm / 0.4));
                    int cap = quick ? BasicStroke.CAP_BUTT : BasicStroke.CAP_ROUND;
                    int join = quick ? BasicStroke.JOIN_BEVEL : BasicStroke.JOIN_ROUND;
                    if (!quick || i >= 2) {          // small streets get their outline when it stops
                        a.setColor(EDGE);
                        a.setStroke(new BasicStroke((float) ((width + 1.6) / each), cap, join));
                        a.draw(area.roads[i]);
                    }
                    a.setColor(quick && i < 2 ? EDGE : ROAD_COLORS[i]);
                    a.setStroke(new BasicStroke((float) (width / each), cap, join));
                    a.draw(area.roads[i]);
                }
                a.dispose();
            }
        }
        g.dispose();
    }

    /**
     * Street names in screen pixels, so they stay the same size at any zoom. A name is skipped
     * if it would sit on top of another one or outside the open part of the map.
     */
    public void drawNames(Graphics2D g, ArrayList<Store> stores, double cx, double cy, double scale,
            double middleX, double middleY, Rectangle open, ArrayList<Rectangle> used) {
        g.setFont(Theme.SMALL);
        FontMetrics fm = g.getFontMetrics();
        HashSet<String> named = new HashSet<String>();
        for (Store s : inView(stores, cx, cy, scale, middleX, middleY)) {
            double each = pixelsPerMetre(scale, s.getLatitude()) * UNIT;
            if (each < 0.6) continue;
            double originX = middleX + (worldX(s.getLongitude()) - cx) * scale;
            double originY = middleY + (worldY(s.getLatitude()) - cy) * scale;
            for (Label label : area(s).labels) {
                if (named.contains(label.name)) continue;
                int width = fm.stringWidth(label.name);
                if (label.length * each < width * 0.5) continue;
                double x = originX + label.x * each;
                double y = originY + label.y * each;
                double angle = label.angle;                  // never upside down
                if (angle > Math.PI / 2) angle -= Math.PI;
                if (angle < -Math.PI / 2) angle += Math.PI;
                int w = (int) (Math.abs(Math.cos(angle)) * width + Math.abs(Math.sin(angle)) * 16);
                int h = (int) (Math.abs(Math.sin(angle)) * width + Math.abs(Math.cos(angle)) * 16);
                Rectangle box = new Rectangle((int) x - w / 2, (int) y - h / 2, w, h);
                if (!open.contains(box)) continue;
                Rectangle spaced = new Rectangle(box.x - 14, box.y - 14, box.width + 28, box.height + 28);
                boolean clash = false;
                for (Rectangle other : used) {
                    if (spaced.intersects(other)) clash = true;
                }
                if (clash) continue;
                used.add(box);
                named.add(label.name);
                Graphics2D text = (Graphics2D) g.create();
                text.translate(x, y);
                text.rotate(angle);
                text.setColor(new Color(255, 255, 255, 215));    // a pale edge keeps it readable
                for (int side = -1; side <= 1; side += 2) {
                    text.drawString(label.name, -width / 2 + side * 1.5f, 4f);
                    text.drawString(label.name, -width / 2f, 4 + side * 1.5f);
                }
                text.setColor(new Color(0x7B, 0x7F, 0x84));
                text.drawString(label.name, -width / 2, 4);
                text.dispose();
            }
        }
    }
}
