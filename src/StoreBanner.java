import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;

/** A card for the chosen location: a small map of its streets, its address and its phone number. */
public class StoreBanner {
    private static final int HEIGHT = 104, MAP = 88;
    private static StoreMap map = new StoreMap();
    private static HashMap<String, BufferedImage> pictures = new HashMap<String, BufferedImage>();

    public static void draw(Graphics2D g, Store store, ArrayList<Store> all, int x, int y, int width) {
        Theme.card(g, x, y, width, HEIGHT);
        Graphics2D clipped = (Graphics2D) g.create();
        clipped.clip(new RoundRectangle2D.Double(x + 8, y + 8, MAP, MAP, 10, 10));
        clipped.drawImage(picture(store, all), x + 8, y + 8, MAP, MAP, null);
        clipped.dispose();
        int cx = x + 8 + MAP / 2, cy = y + 8 + MAP / 2;
        g.setColor(Theme.WHITE);
        g.fillOval(cx - 8, cy - 8, 16, 16);
        g.setColor(store.getAccent());
        g.fillOval(cx - 6, cy - 6, 12, 12);
        g.setStroke(new BasicStroke(1f));

        int left = x + MAP + 22, room = width - MAP - 34;
        g.setFont(Theme.SMALL_BOLD);
        g.drawString(store.getRegion(), left, y + 24);
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString(BasePanel.fit(g, store.getTitle(), room), left, y + 48);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.INK_SOFT);
        g.drawString(BasePanel.fit(g, store.getStreet() + ", " + store.getCity(), room), left, y + 70);
        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.INK);
        g.drawString(store.getPhone(), left, y + 90);
    }

    /** Each map is drawn once, at double size so it stays sharp, then kept. */
    private static BufferedImage picture(Store store, ArrayList<Store> all) {
        String key = store.getNumber();
        BufferedImage picture = pictures.get(key);
        if (picture == null) {
            picture = new BufferedImage(MAP * 2, MAP * 2, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = picture.createGraphics();
            g.scale(2, 2);
            double x = StoreMap.worldX(store.getLongitude()), y = StoreMap.worldY(store.getLatitude());
            double scale = StoreMap.scaleFor(0.2, store.getLatitude());
            boolean finished = MapTiles.draw(g, x, y, scale, MAP / 2, MAP / 2, MAP, MAP);
            if (!MapTiles.isAvailable()) map.draw(g, all, x, y, scale, MAP / 2, MAP / 2, false);
            g.dispose();
            if (finished) pictures.put(key, picture);      // otherwise draw it again with more tiles
        }
        return picture;
    }
}
