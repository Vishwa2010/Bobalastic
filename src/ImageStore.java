import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;

/**
 * Loads BufferedImages from the Images package and keeps them so each file is read once.
 * If a photo file is missing (for example a new item added by the business), it draws a
 * stand-in picture of a cup or a plate so the screen never shows an empty hole.
 */
public class ImageStore {
    private static HashMap<String, BufferedImage> cache = new HashMap<String, BufferedImage>();

    // smaller copies of big photos, so they are shrunk once instead of on every frame
    private static WeakHashMap<BufferedImage, HashMap<Integer, BufferedImage>> small =
            new WeakHashMap<BufferedImage, HashMap<Integer, BufferedImage>>();

    /**
     * A copy of img about as tall as asked (in real screen pixels), made once and kept.
     * Heights are rounded up to steps of 48 so a zooming photo reuses the same copies.
     */
    public static BufferedImage sized(BufferedImage img, double pixelHeight) {
        int height = (int) Math.ceil(pixelHeight / 48) * 48;
        if (img == null || height <= 0 || height >= img.getHeight() * 0.85) return img;
        HashMap<Integer, BufferedImage> copies = small.get(img);
        if (copies == null) {
            copies = new HashMap<Integer, BufferedImage>();
            small.put(img, copies);
        }
        BufferedImage copy = copies.get(height);
        if (copy == null) {
            BufferedImage from = img;
            // halving in steps keeps a shrunk photo smooth
            while (from.getHeight() > height * 2) from = resize(from, from.getWidth() / 2, from.getHeight() / 2);
            copy = resize(from, Math.max(1, img.getWidth() * height / img.getHeight()), height);
            copies.put(height, copy);
        }
        return copy;
    }

    private static BufferedImage resize(BufferedImage img, int w, int h) {
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();
        return result;
    }

    public static BufferedImage load(String fileName) {
        if (fileName == null || fileName.length() == 0) {
            return null;
        }
        if (cache.containsKey(fileName)) {
            return cache.get(fileName);
        }
        BufferedImage image = null;
        try {
            URL url = ImageStore.class.getResource("/Images/" + fileName);
            if (url != null) {
                image = removeWhiteBackground(ImageIO.read(url));
            }
        } catch (IOException e) {
            System.out.println("Could not load image " + fileName + ": " + e.getMessage());
        }
        cache.put(fileName, image);
        return image;
    }

    /** A one-color copy of an image that keeps its see-through parts. Used for the white logo. */
    public static BufferedImage tinted(String fileName, Color color) {
        String key = "tint:" + fileName + color.getRGB();
        if (!cache.containsKey(key)) {
            BufferedImage source = load(fileName);
            BufferedImage result = null;
            if (source != null) {
                result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
                for (int x = 0; x < source.getWidth(); x++) {
                    for (int y = 0; y < source.getHeight(); y++) {
                        result.setRGB(x, y, (source.getRGB(x, y) & 0xff000000) | (color.getRGB() & 0xffffff));
                    }
                }
            }
            cache.put(key, result);
        }
        return cache.get(key);
    }

    /** The item photo, or a drawn stand-in when there is no photo. */
    public static BufferedImage forItem(MenuItem item) {
        BufferedImage photo = load(item.getImageFile());
        if (photo != null) {
            return photo;
        }
        String key = "drawn:" + item.getName();
        if (!cache.containsKey(key)) {
            cache.put(key, item instanceof Drink ? drawCup(item.getName()) : drawPlate(item.getName()));
        }
        return cache.get(key);
    }

    /**
     * Many menu photos sit on a plain white studio background. This flood-fills from the
     * edges and makes that white see-through, so the drink sits on the app's cream color
     * instead of a stark white box. White inside the cup is not touched because the fill
     * only spreads through white pixels that connect to the border.
     */
    private static BufferedImage removeWhiteBackground(BufferedImage source) {
        if (source == null) return null;
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        result.getGraphics().drawImage(source, 0, 0, null);
        if (!isBackgroundWhite(result.getRGB(0, 0)) && !isBackgroundWhite(result.getRGB(w - 1, 0))) {
            return result;
        }
        boolean[] seen = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        for (int x = 0; x < w; x++) {
            stack[top++] = x;
            stack[top++] = (h - 1) * w + x;
        }
        for (int y = 0; y < h; y++) {
            stack[top++] = y * w;
            stack[top++] = y * w + w - 1;
        }
        while (top > 0) {
            int index = stack[--top];
            if (seen[index]) continue;
            seen[index] = true;
            int x = index % w;
            int y = index / w;
            if (!isBackgroundWhite(result.getRGB(x, y))) continue;
            result.setRGB(x, y, 0);
            if (x > 0 && !seen[index - 1]) stack[top++] = index - 1;
            if (x < w - 1 && !seen[index + 1]) stack[top++] = index + 1;
            if (y > 0 && !seen[index - w]) stack[top++] = index - w;
            if (y < h - 1 && !seen[index + w]) stack[top++] = index + w;
        }
        return result;
    }

    private static boolean isBackgroundWhite(int argb) {
        if (((argb >> 24) & 0xff) < 200) return false;   // already see-through, like the logo
        int r = (argb >> 16) & 0xff;
        int g = (argb >> 8) & 0xff;
        int b = argb & 0xff;
        return Math.min(r, Math.min(g, b)) > 238;
    }

    /** True if the photo has a see-through background (a cut-out product shot). */
    public static boolean isCutOut(BufferedImage img) {
        return img != null && ((img.getRGB(0, 0) >> 24) & 0xff) < 20;
    }

    /**
     * Draws a menu photo in a box. Cut-out shots are fitted whole on a colored backdrop;
     * full photos fill the box and are cropped at the edges.
     */
    public static void drawProduct(Graphics2D g, BufferedImage img, int x, int y, int w, int h, Color backdrop) {
        if (isCutOut(img)) {
            g.setColor(backdrop);
            g.fillRect(x, y, w, h);
            int pad = Math.max(4, h / 20);
            drawFit(g, img, x + pad, y + pad, w - pad * 2, h - pad * 2);
        } else {
            drawCover(g, img, x, y, w, h);
        }
    }

    /** Draws img to fill the box, cropping the edges instead of stretching. */
    public static void drawCover(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
        if (img == null) return;
        double scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        img = sized(img, img.getHeight() * scale * g.getTransform().getScaleY());
        scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        int srcW = (int) (w / scale);
        int srcH = (int) (h / scale);
        int srcX = (img.getWidth() - srcW) / 2;
        int srcY = (img.getHeight() - srcH) / 2;
        g.drawImage(img, x, y, x + w, y + h, srcX, srcY, srcX + srcW, srcY + srcH, null);
    }

    /** Draws img inside the box without cropping, centered. */
    public static void drawFit(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
        if (img == null) return;
        double scale = Math.min((double) w / img.getWidth(), (double) h / img.getHeight());
        int dw = (int) (img.getWidth() * scale);
        int dh = (int) (img.getHeight() * scale);
        img = sized(img, dh * g.getTransform().getScaleY());
        g.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
    }

    private static BufferedImage drawCup(String name) {
        BufferedImage img = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.MIST_DARK);
        g.fillRect(0, 0, 400, 400);
        g.setColor(new Color(0xE6, 0xD6, 0xC2));
        g.fillOval(90, 330, 220, 40);

        Color liquid = FlavorPreview.colorForText(name);
        Polygon cup = new Polygon(new int[]{120, 280, 260, 140}, new int[]{110, 110, 350, 350}, 4);
        g.setPaint(new GradientPaint(0, 130, liquid.brighter(), 0, 350, liquid.darker()));
        g.fillPolygon(new int[]{122, 278, 260, 140}, new int[]{140, 140, 350, 350}, 4);
        // boba pearls at the bottom of the cup
        g.setColor(new Color(0x2B, 0x1D, 0x18));
        for (int i = 0; i < 14; i++) {
            int px = 148 + (i % 7) * 15 + (i / 7) * 7;
            int py = 318 - (i / 7) * 14;
            g.fillOval(px, py, 14, 14);
        }
        g.setColor(new Color(255, 255, 255, 90));
        g.fillRect(132, 150, 12, 180);
        g.setColor(new Color(0x3B, 0x2F, 0x2F, 160));
        g.setStroke(new BasicStroke(3f));
        g.drawPolygon(cup);
        // dome lid and straw
        g.setColor(new Color(255, 255, 255, 140));
        g.fillArc(118, 70, 164, 80, 0, 180);
        g.setColor(Theme.INK_SOFT);
        g.drawArc(118, 70, 164, 80, 0, 180);
        g.drawLine(116, 110, 284, 110);
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.RED);
        g.drawLine(215, 40, 205, 300);
        g.dispose();
        return img;
    }

    private static BufferedImage drawPlate(String name) {
        BufferedImage img = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.MIST_DARK);
        g.fillRect(0, 0, 400, 400);
        g.setColor(new Color(0xE0, 0xCF, 0xB9));
        g.fillOval(50, 80, 300, 260);
        g.setColor(Theme.WHITE);
        g.fillOval(60, 85, 280, 240);
        Color food = FlavorPreview.colorForText(name);
        java.util.Random random = new java.util.Random(name.hashCode());
        for (int i = 0; i < 9; i++) {
            g.setColor(i % 3 == 0 ? food.darker() : food);
            g.fillOval(110 + random.nextInt(130), 120 + random.nextInt(110), 50 + random.nextInt(30), 40 + random.nextInt(30));
        }
        g.dispose();
        return img;
    }
}
