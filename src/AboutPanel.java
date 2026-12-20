import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * The story of the brand. Anyone can read it without signing in.
 * The words are from bobablastic.com/about.
 */
public class AboutPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final int[] FACT_NUMBERS = {2016, 6000, 15, 20};
    private static final String[] FACT_ENDS = {"", "+", "+", "+"};
    private static final String[] FACT_TEXT = {"The year we were founded", "Combinations of ingredients",
            "Locations serving boba", "People on the team"};
    /** title, text, drink pictured beside it */
    private static final String[][] STORY = {
            {"Where it started", "Our secret Traditional Honey Boba and more than 50 drink and topping combinations "
                    + "are a highlight of Oregon and Washington's food truck culture. We began as one of the first "
                    + "leading companies selling bubble tea, an invention from Taiwan in the 1980s.",
                    "Brown Sugar Milk Tea"},
            {"How we treat you", "We treat every guest with special care and make sure you like what you have. "
                    + "Taste our drinks, and if for any understandable reason you'd like something else, "
                    + "you can always try a different one.", "Iced Creamy Tea"},
            {"Sustainability goals", "Since 2019 we've been introducing eco friendly packaging and alternatives "
                    + "to single use plastics, such as bamboo straws and Mason jars.", "Hot Drink"}};
    private static final Font NUMBER = Theme.HERO.deriveFont(52f);
    private static final int END = 1980;

    private BobaButton menuButton = new BobaButton("See the menu", 72, 460, 190, 52, Theme.WHITE, Theme.INK);
    private BobaButton contactButton = new BobaButton("Contact us", 72, END + 180, 190, 56);

    public AboutPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() { }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.ABOUT);
        setContentHeight(END + 280);
        if (getScroll() < 660) drawHero(g);
        drawFacts(g);
        drawStory(g);

        g.setColor(Theme.INK);
        g.fillRect(0, END, getWidth(), 280);
        g.setColor(Theme.WHITE);
        g.setFont(Theme.DISPLAY);
        g.drawString("We hope to see you very soon", 72, END + 100);
        g.setFont(Theme.LEAD);
        g.drawString("We're glad to hear your advice, ideas and initiatives.", 72, END + 140);
        contactButton.draw(g);
    }

    private void drawHero(Graphics2D g) {
        g.setColor(Theme.RED);
        g.fillRect(0, 0, getWidth(), 660);

        Graphics2D words = appear(g, reveal("hero", true, 0), 40);
        words.setColor(Theme.WHITE);
        words.setFont(Theme.HERO);
        words.drawString("About us", 68, 290);
        words.setFont(Theme.LEAD);
        drawWrapped(words, "Bobablastic was founded in 2016. We sell bubble tea from food trucks and shops "
                + "in 8 states.", 72, 340, 400, 29);
        words.dispose();
        menuButton.draw(g);

        // the side drinks slide out from behind the middle one
        double spread = reveal("fan", true, 0.15);
        double drift = getScroll() * 0.2;                // the photos scroll a little slower than the page
        drawDrink(g, "Strawberry Chamoy", 830 - 180 * spread, 410 + drift, 340);
        drawDrink(g, "Mango Chamoy", 830 + 180 * spread, 410 + drift, 340);
        drawDrink(g, "Brown Sugar Milk Tea", 830, 376 + drift, 470);
    }

    private void drawDrink(Graphics2D g, String name, double cx, double cy, int height) {
        MenuItem item = app.getMenu().find(name);
        if (item == null) return;
        BufferedImage photo = ImageStore.sized(ImageStore.forItem(item), height * 2);
        double scale = (double) height / photo.getHeight();
        AffineTransform place = AffineTransform.getTranslateInstance(cx - photo.getWidth() * scale / 2, cy - height / 2.0);
        place.scale(scale, scale);
        g.drawImage(photo, place, null);
    }

    /** Four numbers on one row, divided by thin lines, counting up as they come into view. */
    private void drawFacts(Graphics2D g) {
        g.setColor(Theme.LINE);
        g.fillRect(48, 900, 1004, 1);
        for (int i = 0; i < FACT_NUMBERS.length; i++) {
            double in = reveal("fact" + i, getScroll() > 80, i * 0.1);
            Graphics2D fact = appear(g, in, 30);
            int x = 72 + i * 254;
            fact.setColor(Theme.INK);
            fact.setFont(NUMBER);
            int start = i == 0 ? 1990 : 0;
            int number = (int) Math.round(start + (FACT_NUMBERS[i] - start) * in);
            fact.drawString(number + FACT_ENDS[i], x, 800);
            fact.setFont(Theme.BODY);
            fact.setColor(Theme.MUTED);
            fact.drawString(FACT_TEXT[i], x, 838);
            fact.dispose();
            if (i > 0) {
                g.setColor(Theme.LINE);
                g.fillRect(x - 28, 748, 1, 100);
            }
        }
    }

    /** Photo and words swap sides on each row, and slide in from opposite edges. */
    private void drawStory(Graphics2D g) {
        for (int i = 0; i < STORY.length; i++) {
            int top = 950 + i * 335;
            double in = reveal("story" + i, top - getScroll() < 600, 0);
            boolean photoLeft = i % 2 == 0;
            int panel = photoLeft ? 48 : 562;
            int words = photoLeft ? 586 : 72;

            Graphics2D picture = (Graphics2D) g.create();
            picture.translate((1 - in) * (photoLeft ? -90 : 90), 0);
            picture.setColor(Theme.MIST);
            picture.fillRoundRect(panel, top, 490, 310, Theme.CORNER, Theme.CORNER);
            MenuItem item = app.getMenu().find(STORY[i][2]);
            if (item != null) ImageStore.drawFit(picture, ImageStore.forItem(item), panel + 105, top + 18, 280, 274);
            picture.dispose();

            Graphics2D text = appear(g, in, 40);
            text.setColor(Theme.INK);
            text.setFont(Theme.TITLE);
            text.drawString(STORY[i][0], words, top + 90);
            text.setColor(Theme.INK_SOFT);
            text.setFont(Theme.LEAD);
            drawWrapped(text, STORY[i][1], words, top + 132, 440, 29);
            text.dispose();
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (handleHeaderClick(e.getX(), e.getY())) return;
        if (menuButton.contains(e.getX(), pageY(e))) app.show(BobaApp.MENU);
        else if (contactButton.contains(e.getX(), pageY(e))) app.show(BobaApp.CONTACT);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        menuButton.setPressed(menuButton.contains(e.getX(), pageY(e)));
        contactButton.setPressed(contactButton.contains(e.getX(), pageY(e)));
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        menuButton.setPressed(false);
        contactButton.setPressed(false);
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_DOWN) scrollBy(200);
        if (e.getKeyCode() == KeyEvent.VK_UP) scrollBy(-200);
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) app.show(BobaApp.WELCOME);
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
