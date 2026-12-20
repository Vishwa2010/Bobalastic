import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Makes a flavored version of a real drink photo. It walks every pixel of the BufferedImage,
 * finds the drink inside the cup (a rounded box in the middle, skipping the bright lid
 * and highlights and the dark boba pearls), and shifts its color toward the chosen flavor
 * while keeping the photo's original light and shadow. With two flavors, the top of the
 * drink takes the first flavor and the bottom takes the second, blended where they meet,
 * like a layered drink. The result is a still image that looks like the original photo.
 */
public class FlavorPreview {
    private static HashMap<String, Color> flavorColors = new HashMap<String, Color>();
    private static HashMap<String, BufferedImage> made = new HashMap<String, BufferedImage>();

    static {
        flavorColors.put("Almond", new Color(0xE9, 0xD8, 0xC0));
        flavorColors.put("Avocado", new Color(0xA9, 0xC2, 0x6B));
        flavorColors.put("Banana", new Color(0xF2, 0xDE, 0x8A));
        flavorColors.put("Berry-Banana", new Color(0xC9, 0x6F, 0x8E));
        flavorColors.put("Blueberry", new Color(0x6E, 0x5E, 0xA8));
        flavorColors.put("Chocolate", new Color(0x6B, 0x45, 0x32));
        flavorColors.put("Coconut", new Color(0xF1, 0xEC, 0xE1));
        flavorColors.put("Coffee", new Color(0x8A, 0x60, 0x45));
        flavorColors.put("Honeydew", new Color(0xB7, 0xDB, 0x9B));
        flavorColors.put("Kiwi", new Color(0x8F, 0xB8, 0x4E));
        flavorColors.put("Lavender", new Color(0xB9, 0xA6, 0xD6));
        flavorColors.put("Lemonade", new Color(0xF4, 0xE7, 0x9A));
        flavorColors.put("Lychee", new Color(0xF2, 0xDA, 0xD8));
        flavorColors.put("Mango", new Color(0xF2, 0xA6, 0x3A));
        flavorColors.put("Matcha", new Color(0x86, 0xA8, 0x5C));
        flavorColors.put("Milk Tea", new Color(0xC9, 0xA0, 0x78));
        flavorColors.put("Orange", new Color(0xF0, 0x8C, 0x3A));
        flavorColors.put("Passion Fruit", new Color(0xE8, 0xB3, 0x3A));
        flavorColors.put("Peach", new Color(0xF4, 0xB0, 0x8A));
        flavorColors.put("Pineapple", new Color(0xF3, 0xD0, 0x4F));
        flavorColors.put("Raspberry", new Color(0xC8, 0x3E, 0x5E));
        flavorColors.put("Rose", new Color(0xE9, 0xA7, 0xB4));
        flavorColors.put("Strawberry", new Color(0xE8, 0x7D, 0x8C));
        flavorColors.put("Taro", new Color(0xB4, 0x9A, 0xC8));
        flavorColors.put("Thai Tea", new Color(0xE0, 0x8A, 0x45));
        flavorColors.put("Vanilla", new Color(0xF2, 0xE6, 0xC8));
        flavorColors.put("Watermelon", new Color(0xEE, 0x6F, 0x6F));
    }

    public static Color colorFor(String flavor) {
        Color color = flavorColors.get(flavor);
        return color == null ? new Color(0xC9, 0xA0, 0x78) : color;
    }

    /** Picks a likely drink color from any text, such as an item name. */
    public static Color colorForText(String text) {
        String lower = text.toLowerCase();
        for (String flavor : flavorColors.keySet()) {
            if (lower.contains(flavor.toLowerCase())) {
                return flavorColors.get(flavor);
            }
        }
        if (lower.contains("brown sugar") || lower.contains("caramel")) return new Color(0xB0, 0x77, 0x45);
        if (lower.contains("mocha") || lower.contains("cookie") || lower.contains("chili")) return new Color(0x8A, 0x55, 0x3C);
        if (lower.contains("cheese") || lower.contains("fries") || lower.contains("corn")) return new Color(0xE8, 0xB8, 0x4A);
        if (lower.contains("tea") || lower.contains("palmer")) return new Color(0xB8, 0x7A, 0x3E);
        return new Color(0xD6, 0xB8, 0x92);
    }

    /** Returns the photo recolored for these flavors. Results are cached per drink and flavor set. */
    public static BufferedImage create(String itemName, BufferedImage base, ArrayList<String> flavors) {
        if (base == null || flavors.size() == 0) {
            return base;
        }
        String key = itemName + ":" + String.join("+", flavors);
        if (made.containsKey(key)) {
            return made.get(key);
        }
        int w = base.getWidth();
        int h = base.getHeight();
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Color top = colorFor(flavors.get(0));
        Color bottom = colorFor(flavors.get(flavors.size() - 1));

        double cx = w * 0.5;
        double cy = h * 0.60;
        double rx = w * 0.30;
        double ry = h * 0.385;

        // first pass: average lightness of the drink, so the flavor color lands at that brightness
        double lightSum = 0;
        int lightCount = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                if (dx * dx * dx * dx + dy * dy * dy * dy < 1) {
                    int pixel = base.getRGB(x, y);
                    double light = brightness(pixel);
                    if (((pixel >> 24) & 0xff) >= 20 && !isWhite(pixel) && light >= 0.22) {
                        lightSum += light;
                        lightCount++;
                    }
                }
            }
        }
        double averageLight = lightCount == 0 ? 0.8 : lightSum / lightCount;

        for (int y = 0; y < h; y++) {
            // where this row sits in the drink, 0 at the top of the oval and 1 at the bottom
            double depth = Math.max(0, Math.min(1, (y - (cy - ry)) / (2 * ry)));
            double mix = Math.max(0, Math.min(1, (depth - 0.38) / 0.24));
            Color target = blend(top, bottom, mix);
            for (int x = 0; x < w; x++) {
                int argb = base.getRGB(x, y);
                int a = (argb >> 24) & 0xff;
                int r = (argb >> 16) & 0xff;
                int gr = (argb >> 8) & 0xff;
                int b = argb & 0xff;
                double dx = (x - cx) / rx;
                double dy = (y - cy) / ry;
                // rounded-rectangle shape (squircle) to match the straight sides of the cup
                double dist = dx * dx * dx * dx + dy * dy * dy * dy;
                double light = brightness(argb);
                // leave the background, ice, lid shine and the dark boba pearls as they are
                if (a < 20 || dist >= 1 || isWhite(argb) || light < 0.22) {
                    result.setRGB(x, y, argb);
                    continue;
                }
                // fade the effect out toward the edge of the box so there is no hard line
                double strength = 0.82 * Math.min(1, (1 - dist) * 3);
                // keep the shading: a pixel lighter than the drink's average gets a lighter flavor color
                double shade = light / averageLight;
                int nr = clamp(target.getRed() * shade);
                int ng = clamp(target.getGreen() * shade);
                int nb = clamp(target.getBlue() * shade);
                int outR = clamp(r + (nr - r) * strength);
                int outG = clamp(gr + (ng - gr) * strength);
                int outB = clamp(b + (nb - b) * strength);
                result.setRGB(x, y, (a << 24) | (outR << 16) | (outG << 8) | outB);
            }
        }
        made.put(key, result);
        return result;
    }

    /** Brightest of the three channels, 0 to 1. A deep red counts as bright, a pearl as dark. */
    private static double brightness(int argb) {
        int r = (argb >> 16) & 0xff;
        int g = (argb >> 8) & 0xff;
        int b = argb & 0xff;
        return Math.max(r, Math.max(g, b)) / 255.0;
    }

    /** True for white or near-white pixels: background, ice and highlights. */
    private static boolean isWhite(int argb) {
        int r = (argb >> 16) & 0xff;
        int g = (argb >> 8) & 0xff;
        int b = argb & 0xff;
        return Math.min(r, Math.min(g, b)) > 225;
    }

    private static Color blend(Color a, Color b, double t) {
        return new Color(clamp(a.getRed() + (b.getRed() - a.getRed()) * t),
                clamp(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                clamp(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, Math.round(value)));
    }
}
