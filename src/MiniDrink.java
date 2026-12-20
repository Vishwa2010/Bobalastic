import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * One small drink tile on the home page's scrolling screen. It is also a node in a circular
 * linked list: next always points to another drink, and the last one points back to the first,
 * so the row of drinks can go round forever.
 */
public class MiniDrink {
    public static final int WIDTH = 190;
    public static final int HEIGHT = 220;
    private static final int PHOTO_W = 174;
    private static final int PHOTO_H = 154;

    private MenuItem item;
    private MiniDrink next;
    private BufferedImage sharp;     // the whole tile drawn once at double size,
    private BufferedImage plain;     // and once at normal size, so every frame stays quick

    public MiniDrink(MenuItem item) {
        this.item = item;
        sharp = render(2);
        plain = render(1);
    }

    private BufferedImage render(int scale) {
        BufferedImage image = new BufferedImage(WIDTH * scale, HEIGHT * scale, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D tile = image.createGraphics();
        tile.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        tile.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        tile.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        tile.scale(scale, scale);
        tile.setColor(Color.WHITE);
        tile.fill(new RoundRectangle2D.Double(0, 0, WIDTH, HEIGHT, 22, 22));
        ImageStore.drawProduct(tile, ImageStore.forItem(item), 8, 8, PHOTO_W, PHOTO_H, Theme.MIST_DARK);
        tile.setFont(Theme.SMALL_BOLD);
        tile.setColor(Theme.INK);
        tile.drawString(BasePanel.fit(tile, item.getName(), PHOTO_W), 10, 186);
        tile.setFont(Theme.SMALL);
        tile.setColor(Theme.MUTED);
        tile.drawString(FileHelper.money(item.getPrice()), 10, 207);
        tile.dispose();
        return image;
    }

    public void draw(Graphics2D g, double x, double y, boolean highDetail) {
        g.drawImage(highDetail ? sharp : plain, (int) Math.round(x), (int) Math.round(y), WIDTH, HEIGHT, null);
    }

    public MenuItem getItem() { return item; }
    public MiniDrink getNext() { return next; }
    public void setNext(MiniDrink next) { this.next = next; }
}
