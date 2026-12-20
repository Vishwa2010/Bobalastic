import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.SwingUtilities;

/**
 * The "Positron" web map. Map data comes from OpenFreeMap (free, no key) in square pieces,
 * which are downloaded in the background, painted here with the Positron colors and kept.
 * Data OpenStreetMap contributors, OpenMapTiles schema.
 */
public class MapTiles {
    private static final int SIZE = 512;                  // a tile's size on screen at its own zoom
    private static final File FOLDER = new File(System.getProperty("java.io.tmpdir"), "bobablastic-map");

    private static final Color LAND = new Color(242, 243, 240);
    private static final Color RESIDENTIAL = new Color(234, 234, 230);
    private static final Color PARK = new Color(230, 233, 229);
    private static final Color WOOD = new Color(220, 224, 220);
    private static final Color WATER = new Color(194, 200, 202);
    private static final Color BUILDING = new Color(234, 234, 229);
    private static final Color BUILDING_EDGE = new Color(219, 219, 218);
    private static final Color MINOR = new Color(224, 224, 224);
    private static final Color CASING = new Color(213, 213, 213);
    private static final Color SUBTLE = new Color(214, 214, 212);
    private static final Color BORDER = new Color(179, 179, 179);

    /** A name to write on the map, at a world position. */
    private static class Label {
        private String text;
        private String kind;
        private double x, y, angle;
        private int order;                                // lower is written first
    }

    private static class Tile {
        private BufferedImage image;
        private ArrayList<Label> labels = new ArrayList<Label>();
    }

    private static Map<String, Tile> tiles = new LinkedHashMap<String, Tile>(16, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Tile> eldest) {
            return size() > 80;                           // the least recently drawn is let go
        }
    };
    private static HashMap<String, Long> asked = new HashMap<String, Long>();
    private static int version;
    private static String source;                         // where this week's tiles live

    // newest request first, so where the camera is now beats where it has been
    private static ThreadPoolExecutor loaders = new ThreadPoolExecutor(4, 4, 1, TimeUnit.SECONDS,
            new LinkedBlockingDeque<Runnable>() {
                public boolean offer(Runnable job) { return offerFirst(job); }
            }, new ThreadFactory() {
                public Thread newThread(Runnable job) {
                    Thread thread = new Thread(job);
                    thread.setDaemon(true);
                    return thread;
                }
            });

    public static int getVersion() { return version; }

    /** False until a first tile has arrived, for example when there's no internet. */
    public static boolean isAvailable() { return version > 0; }

    private static int levelFor(double scale) {
        return (int) Math.max(2, Math.min(17, Math.round(Math.log(scale / SIZE) / Math.log(2))));
    }

    /**
     * Draws the view. cx and cy are the world position shown at (middleX, middleY).
     * Returns true when every tile was there at full detail.
     */
    public static boolean draw(Graphics2D page, double cx, double cy, double scale,
            double middleX, double middleY, int width, int height) {
        Graphics2D g = (Graphics2D) page.create();
        g.setColor(LAND);
        g.fillRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int z = levelFor(scale);
        int count = 1 << z;
        double size = scale / count;
        double left = middleX - cx * scale, top = middleY - cy * scale;
        boolean complete = true;
        for (int tx = Math.max(0, (int) Math.floor(-left / size)); tx < count && tx * size + left < width; tx++) {
            for (int ty = Math.max(0, (int) Math.floor(-top / size)); ty < count && ty * size + top < height; ty++) {
                // whole screen pixels on both edges, so no seams show between tiles
                int x = (int) Math.floor(left + tx * size), y = (int) Math.floor(top + ty * size);
                int w = (int) Math.floor(left + (tx + 1) * size) - x;
                int h = (int) Math.floor(top + (ty + 1) * size) - y;
                Tile tile = get(z, tx, ty);
                if (tile != null) {
                    g.drawImage(tile.image, x, y, w, h, null);
                    continue;
                }
                complete = false;
                // until it arrives, stretch the matching part of a wider tile already here
                for (int up = 1; up <= 8 && z - up >= 0; up++) {
                    Tile wider = tiles.get((z - up) + "/" + (tx >> up) + "/" + (ty >> up));
                    if (wider == null) continue;
                    int parts = 1 << up;
                    double cut = wider.image.getWidth() / (double) parts;
                    int sx = (int) ((tx % parts) * cut), sy = (int) ((ty % parts) * cut);
                    int span = Math.max(1, (int) cut);
                    g.drawImage(wider.image, x, y, x + w, y + h, sx, sy, sx + span, sy + span, null);
                    break;
                }
            }
        }
        g.dispose();
        return complete;
    }

    /** Writes place and street names, skipping any that would overlap. */
    public static void drawNames(Graphics2D g, double cx, double cy, double scale,
            double middleX, double middleY, Rectangle open) {
        double zoom = Math.log(scale / SIZE) / Math.log(2);
        int z = levelFor(scale);
        double size = scale / (1 << z);
        double left = middleX - cx * scale, top = middleY - cy * scale;
        ArrayList<Label> names = new ArrayList<Label>();
        for (int tx = (int) Math.floor((open.x - left) / size); tx <= (open.x + open.width - left) / size; tx++) {
            for (int ty = (int) Math.floor((open.y - top) / size); ty <= (open.y + open.height - top) / size; ty++) {
                Tile tile = tiles.get(z + "/" + tx + "/" + ty);
                if (tile != null) names.addAll(tile.labels);
            }
        }
        Collections.sort(names, (a, b) -> a.order - b.order);
        ArrayList<Rectangle> used = new ArrayList<Rectangle>();
        HashSet<String> written = new HashSet<String>();
        for (Label label : names) {
            if (written.contains(label.text) || !shows(label.kind, zoom)) continue;
            boolean caps = label.kind.equals("state") || label.kind.equals("area");
            String text = caps ? label.text.toUpperCase() : label.text;
            float points = label.kind.equals("city") ? 14f : label.kind.equals("country") ? 15f
                    : label.kind.equals("town") ? 12.5f : 11f;
            Font font = Theme.SMALL.deriveFont(label.kind.equals("water") ? Font.ITALIC : Font.PLAIN, points);
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int width = fm.stringWidth(text);
            int x = (int) (left + label.x * scale), y = (int) (top + label.y * scale);
            int w = (int) (Math.abs(Math.cos(label.angle)) * width + Math.abs(Math.sin(label.angle)) * 14);
            int h = (int) (Math.abs(Math.sin(label.angle)) * width + Math.abs(Math.cos(label.angle)) * 14);
            int room = label.kind.equals("minor") || label.kind.equals("major") ? 22 : 6;     // air around names
            Rectangle box = new Rectangle(x - w / 2 - room, y - h / 2 - room, w + room * 2, h + room * 2);
            if (!open.contains(box)) continue;
            boolean clash = false;
            for (Rectangle other : used) {
                if (box.intersects(other)) clash = true;
            }
            if (clash) continue;
            used.add(box);
            written.add(label.text);
            Graphics2D ink = (Graphics2D) g.create();
            ink.translate(x, y);
            ink.rotate(label.angle);
            ink.setColor(new Color(255, 255, 255, 190));
            for (int side = -1; side <= 1; side += 2) {
                ink.drawString(text, -width / 2f + side * 1.3f, 4f);
                ink.drawString(text, -width / 2f, 4 + side * 1.3f);
            }
            ink.setColor(label.kind.equals("water") ? new Color(73, 94, 145)
                    : label.kind.equals("city") || label.kind.equals("town") ? new Color(40, 40, 40)
                    : new Color(112, 112, 112));
            ink.drawString(text, -width / 2f, 4f);
            ink.dispose();
        }
    }

    private static boolean shows(String kind, double zoom) {
        if (kind.equals("country")) return zoom < 6;
        if (kind.equals("state")) return zoom >= 3 && zoom < 8;
        if (kind.equals("city")) return zoom >= 3 && zoom < 14;
        if (kind.equals("town")) return zoom >= 7 && zoom < 15;
        if (kind.equals("village") || kind.equals("area")) return zoom >= 10.5;
        if (kind.equals("major")) return zoom >= 12;
        if (kind.equals("minor")) return zoom >= 14;
        return true;
    }

    /** Asks for the tiles of a place before the camera gets there. */
    public static void prefetch(double cx, double cy, double scale, int width, int height) {
        int z = levelFor(scale);
        double size = scale / (1 << z);
        for (int tx = (int) ((cx * scale - width / 2) / size); tx <= (cx * scale + width / 2) / size; tx++) {
            for (int ty = (int) ((cy * scale - height / 2) / size); ty <= (cy * scale + height / 2) / size; ty++) {
                get(z, tx, ty);
            }
        }
    }

    /** The tile if it's ready, otherwise null after starting to make it. */
    private static Tile get(final int z, final int x, final int y) {
        final String key = z + "/" + x + "/" + y;
        Tile tile = tiles.get(key);
        Long last = asked.get(key);
        if (tile == null && (last == null || System.currentTimeMillis() - last > 15000)) {
            asked.put(key, System.currentTimeMillis());
            loaders.execute(new Runnable() {
                public void run() {
                    final Tile made = make(z, x, y);
                    if (made == null) return;
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() {
                            tiles.put(key, made);
                            asked.remove(key);
                            version++;
                            for (Frame frame : Frame.getFrames()) frame.repaint();
                        }
                    });
                }
            });
        }
        return tile;
    }

    private static byte[] fetch(String address) throws IOException {
        URLConnection link = URI.create(address).toURL().openConnection();
        link.setRequestProperty("User-Agent", "boba-course-map/1.0");
        link.setConnectTimeout(8000);
        link.setReadTimeout(8000);
        try (InputStream in = link.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private static synchronized String source() throws IOException {
        if (source == null) {
            Matcher found = Pattern.compile("\"(https://[^\"]*\\{z\\}[^\"]*)\"")
                    .matcher(new String(fetch("https://tiles.openfreemap.org/planet"), "UTF-8"));
            if (!found.find()) throw new IOException("No tile address");
            source = found.group(1);
        }
        return source;
    }

    /** Downloads (or reads back) the data for one tile and paints it. */
    private static Tile make(int z, int x, int y) {
        int deeper = Math.max(0, z - 14);                  // past zoom 14 a piece of a tile is enlarged
        int dz = z - deeper, dx = x >> deeper, dy = y >> deeper;
        File file = new File(FOLDER, dz + "_" + dx + "_" + dy + ".pbf");
        try {
            byte[] bytes;
            if (file.exists()) {
                bytes = Files.readAllBytes(file.toPath());
            } else {
                bytes = fetch(source().replace("{z}", "" + dz).replace("{x}", "" + dx).replace("{y}", "" + dy));
                FOLDER.mkdirs();
                File part = File.createTempFile("tile", ".part", FOLDER);
                Files.write(part.toPath(), bytes);
                Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return paint(new VectorData(bytes), z, x, y, deeper);
        } catch (IOException e) {
            return null;                                    // offline: the drawn map is used instead
        }
    }

    private static Tile paint(VectorData data, int z, int x, int y, int deeper) {
        Tile tile = new Tile();
        tile.image = new BufferedImage(SIZE * 2, SIZE * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tile.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(LAND);
        g.fillRect(0, 0, SIZE * 2, SIZE * 2);
        double parts = 1 << deeper;
        double each = SIZE * 2 * parts / data.getExtent();       // image pixels per data unit
        g.translate(-(x % (int) parts) * SIZE * 2, -(y % (int) parts) * SIZE * 2);
        g.scale(each, each);
        double unit = 2 / each;                                 // data units per screen pixel

        for (VectorData.Feature f : data.layer("landuse")) {
            if (f.getType() == 3 && f.text("class").equals("residential")) fill(g, f, RESIDENTIAL);
        }
        for (VectorData.Feature f : data.layer("park")) {
            if (f.getType() == 3) fill(g, f, PARK);
        }
        for (VectorData.Feature f : data.layer("landcover")) {
            if (z >= 10 && f.text("class").equals("wood")) fill(g, f, WOOD);
        }
        for (VectorData.Feature f : data.layer("water")) {
            if (f.getType() == 3 && !f.text("brunnel").equals("tunnel")) fill(g, f, WATER);
        }
        for (VectorData.Feature f : data.layer("waterway")) {
            if (f.getType() == 2) line(g, f, WATER, unit);
        }
        if (z >= 13) {
            for (VectorData.Feature f : data.layer("building")) {
                fill(g, f, BUILDING);
                line(g, f, BUILDING_EDGE, unit * 0.8);
            }
        }
        ArrayList<VectorData.Feature> ways = data.layer("transportation");
        for (VectorData.Feature f : ways) {
            String kind = f.text("class");
            if (f.getType() != 2) continue;
            if (kind.equals("path") && z >= 14) line(g, f, RESIDENTIAL, unit * width(z, 1.2, 13, 1, 20, 10));
            if (z >= 12 && (kind.equals("minor") || kind.equals("service") || kind.equals("track"))) {
                line(g, f, z >= 14 ? Color.WHITE : MINOR, unit * width(z, 1.55, 13, 1.8, 20, 20));
            }
            if (kind.equals("rail") && z >= 13) line(g, f, MINOR, unit);
        }
        // every casing first, then every white centre, so crossings join up
        for (int pass = 0; pass < 2; pass++) {
            for (VectorData.Feature f : ways) {
                String kind = f.text("class");
                if (f.getType() != 2) continue;
                if (kind.equals("primary") || kind.equals("secondary") || kind.equals("tertiary")
                        || kind.equals("trunk")) {
                    if (z < 11) {
                        if (pass == 0 && z >= 6) line(g, f, SUBTLE, unit * 1.3);
                    } else {
                        line(g, f, pass == 0 ? CASING : Color.WHITE,
                                unit * (pass == 0 ? width(z, 1.3, 10, 3, 20, 23) : width(z, 1.3, 10, 2, 20, 20)));
                    }
                } else if (kind.equals("motorway")) {
                    if (z < 7) {
                        if (pass == 0 && z >= 4) line(g, f, SUBTLE, unit * 1.2);
                    } else {
                        line(g, f, pass == 0 ? CASING : Color.WHITE,
                                unit * (pass == 0 ? width(z, 1.4, 6, 3, 20, 40) : width(z, 1.4, 6, 1.3, 20, 30)));
                    }
                }
            }
        }
        for (VectorData.Feature f : data.layer("boundary")) {
            double admin = f.number("admin_level", 9);
            if (f.number("maritime", 0) == 1) continue;
            if (admin == 2) line(g, f, BORDER, unit * 1.2);
            else if (admin == 4 && z >= 3) line(g, f, CASING, unit);
        }
        g.dispose();
        addLabels(tile, data, z, x, y, deeper);
        return tile;
    }

    private static void fill(Graphics2D g, VectorData.Feature f, Color color) {
        g.setColor(color);
        g.fill(f.getPath());
    }

    private static void line(Graphics2D g, VectorData.Feature f, Color color, double width) {
        g.setColor(color);
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(f.getPath());
    }

    /** Line width at a zoom level, growing between two points the way web map styles do it. */
    private static double width(double zoom, double base, double z0, double w0, double z1, double w1) {
        double t = (Math.pow(base, Math.max(z0, Math.min(z1, zoom)) - z0) - 1) / (Math.pow(base, z1 - z0) - 1);
        return w0 + (w1 - w0) * t;
    }

    /** "Southeast Powell Boulevard" reads better on a map as "SE Powell Blvd". */
    private static String shorten(String name) {
        String[][] words = {{"Northeast ", "NE "}, {"Northwest ", "NW "}, {"Southeast ", "SE "},
                {"Southwest ", "SW "}, {" Boulevard", " Blvd"}, {" Avenue", " Ave"}, {" Street", " St"},
                {" Road", " Rd"}, {" Drive", " Dr"}, {" Highway", " Hwy"}};
        for (String[] word : words) name = name.replace(word[0], word[1]);
        return name;
    }

    private static void addLabels(Tile tile, VectorData data, int z, int x, int y, int deeper) {
        double world = 1 << z;
        double parts = 1 << deeper;
        String[] layers = {"place", "water_name", "transportation_name"};
        for (String layer : layers) {
            for (VectorData.Feature f : data.layer(layer)) {
                String text = f.text("name_en").length() > 0 ? f.text("name_en") : f.text("name");
                double[] p = f.getPoints();
                if (text.length() == 0 || p.length < 2) continue;
                Label label = new Label();
                label.text = layer.equals("transportation_name") ? shorten(text) : text;
                String kind = f.text("class");
                double px = p[0], py = p[1];
                if (layer.equals("place")) {
                    label.kind = kind.equals("suburb") || kind.equals("neighbourhood") || kind.equals("quarter")
                            ? "area" : kind.equals("province") ? "state" : kind;
                    int group = label.kind.equals("country") ? 0 : label.kind.equals("state") ? 200
                            : label.kind.equals("city") ? 100 : label.kind.equals("town") ? 300 : 400;
                    label.order = group + (int) f.number("rank", 50);
                } else if (layer.equals("water_name")) {
                    label.kind = "water";
                    label.order = 500;
                } else {
                    label.kind = kind.equals("minor") || kind.equals("service") ? "minor" : "major";
                    label.order = label.kind.equals("major") ? 600 : 700;
                    double longest = 0;                     // written along its longest straight part
                    for (int i = 0; i + 3 < p.length; i += 2) {
                        double length = Math.hypot(p[i + 2] - p[i], p[i + 3] - p[i + 1]);
                        if (length <= longest) continue;
                        longest = length;
                        px = (p[i] + p[i + 2]) / 2;
                        py = (p[i + 1] + p[i + 3]) / 2;
                        label.angle = Math.atan2(p[i + 3] - p[i + 1], p[i + 2] - p[i]);
                    }
                    if (label.angle > Math.PI / 2) label.angle -= Math.PI;
                    if (label.angle < -Math.PI / 2) label.angle += Math.PI;
                }
                double tx = px / data.getExtent() * parts - x % (int) parts;
                double ty = py / data.getExtent() * parts - y % (int) parts;
                if (tx < 0 || ty < 0 || tx >= 1 || ty >= 1) continue;    // a neighbouring tile has it
                label.x = (x + tx) / world;
                label.y = (y + ty) / world;
                tile.labels.add(label);
            }
        }
    }
}
