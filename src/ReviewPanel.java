import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

/**
 * Customers rate the truck and read what others said, highest ratings first.
 * The summary on the left stays put while the reviews scroll; clicking a bar shows one rating.
 */
public class ReviewPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final int LEFT = 48;
    private static final int LIST_X = 400;
    private static final int LIST_WIDTH = 652;
    private static final int TEXT_WIDTH = LIST_WIDTH - 48;
    private static final Color[] AVATARS = {Theme.RED, Theme.TARO, Theme.MATCHA, Theme.TOMATO, Theme.INK_SOFT};

    private Rectangle[] starBoxes = new Rectangle[5];
    private Rectangle[] barRows = new Rectangle[5];        // screen coordinates, 5 stars first
    private Rectangle allLink = new Rectangle(LEFT, 484, 170, 28);
    private int rating;
    private int filter;                                    // 0 shows every rating
    private TextBox nameBox = new TextBox("Your name", 424, 200, 300, 42, 24);
    private TextBox reviewBox = new TextBox("What did you get, and how was it?", 424, 252, 604, 90, 240);
    private BobaButton submitButton = new BobaButton("Post review", 424, 354, 160, 44);
    private String message = "";
    private boolean messageIsError;

    public ReviewPanel(BobaApp app) {
        super(app);
        for (int i = 0; i < 5; i++) {
            starBoxes[i] = new Rectangle(424 + i * 44, 146, 40, 40);
            barRows[i] = new Rectangle(LEFT, 312 + i * 32, 300, 30);
        }
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        message = "";
        rating = 0;
        filter = 0;
        reviewBox.clear();
        reviewBox.setFocused(false);
        nameBox.setFocused(false);
        showForm();
    }

    /** The text box and post button only exist once a star has been picked. */
    private void showForm() {
        boolean open = rating > 0;
        nameBox.setVisible(open);
        reviewBox.setVisible(open);
        submitButton.setVisible(open);
    }

    /** Five-point star built from a Polygon. Used on both sides of the app. */
    public static void drawStar(Graphics2D g, int cx, int cy, int radius, boolean filled) {
        Polygon star = new Polygon();
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 5 * i - Math.PI / 2;
            double r = i % 2 == 0 ? radius : radius * 0.45;
            star.addPoint((int) Math.round(cx + Math.cos(angle) * r), (int) Math.round(cy + Math.sin(angle) * r));
        }
        g.setColor(filled ? Theme.GOLD : Theme.LINE);
        g.fillPolygon(star);
    }

    public static void drawStars(Graphics2D g, int x, int y, int rating, int radius) {
        for (int i = 0; i < 5; i++) {
            drawStar(g, x + radius + i * (radius * 2 + 4), y, radius, i < rating);
        }
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.REVIEWS);
        g.setColor(Theme.MIST);
        g.fillRect(0, getScroll() - 40, getWidth(), getHeight() + 80);

        int listTop = drawComposer(g);
        drawReviewList(g, listTop);
        drawSummary(g);
    }

    /** Average, stars and one bar for each rating. Drawn shifted by the scroll so it stays in place. */
    private void drawSummary(Graphics2D page) {
        Graphics2D g = (Graphics2D) page.create();
        g.translate(0, getScroll());
        ReviewManager reviews = app.getReviews();
        int total = reviews.getSorted().size();

        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString("Reviews", LEFT, 140);
        g.setFont(Theme.HERO);
        g.drawString(String.format("%.1f", reviews.getAverage()), LEFT, 232);
        drawStars(g, LEFT + 126, 208, (int) Math.round(reviews.getAverage()), 11);
        g.setFont(Theme.BODY);
        g.setColor(Theme.MUTED);
        g.drawString("Average of " + total + " reviews", LEFT, 272);

        double grown = reveal("bars", true, 0.12);
        for (int i = 0; i < 5; i++) {
            int stars = 5 - i;
            Rectangle row = barRows[i];
            boolean hover = isHover(new Rectangle(row.x, row.y + getScroll(), row.width, row.height));
            if (hover) BobaButton.markPointerOver();
            double on = lift("bar" + stars, hover || filter == stars);
            g.setColor(new Color(255, 255, 255, (int) (255 * on)));
            g.fillRoundRect(row.x - 10, row.y, row.width + 20, row.height, 30, 30);
            g.setColor(Theme.INK);
            g.setFont(filter == stars ? Theme.BODY_BOLD : Theme.BODY);
            g.drawString(String.valueOf(stars), row.x, row.y + 20);
            drawStar(g, row.x + 20, row.y + 15, 7, true);
            g.setColor(Theme.LINE);
            g.fillRoundRect(row.x + 38, row.y + 11, 224, 8, 8, 8);
            int filled = total == 0 ? 0 : (int) Math.round(224.0 * reviews.countFor(stars) / total * grown);
            g.setColor(Theme.GOLD);
            g.fillRoundRect(row.x + 38, row.y + 11, filled, 8, 8, 8);
            g.setColor(Theme.MUTED);
            drawRight(g, String.valueOf(reviews.countFor(stars)), row.x + row.width - 8, row.y + 20);
        }
        if (filter != 0) {
            boolean hover = isHover(new Rectangle(allLink.x, allLink.y + getScroll(), allLink.width, allLink.height));
            if (hover) BobaButton.markPointerOver();
            g.setFont(Theme.BODY_BOLD);
            g.setColor(hover ? Theme.INK : Theme.RED);
            g.drawString("Show all reviews", allLink.x, allLink.y + 20);
        }
        g.dispose();
    }

    /** The card for writing a review. It grows open once a star is picked. Returns where the list starts. */
    private int drawComposer(Graphics2D g) {
        double open = lift("composer", rating > 0);
        int height = 108 + (int) Math.round(open * 210);
        Theme.card(g, LIST_X, 96, LIST_WIDTH, height);
        g.setColor(Theme.INK);
        g.setFont(Theme.HEADING);
        g.drawString("How was your visit?", 424, 132);

        int preview = rating;
        for (int i = 0; i < 5; i++) {
            if (isHover(starBoxes[i])) {
                preview = i + 1;
                BobaButton.markPointerOver();
            }
        }
        for (int i = 0; i < 5; i++) {
            drawStar(g, starBoxes[i].x + 20, starBoxes[i].y + 20, 17, i < preview);
        }
        g.setFont(Theme.BODY);
        if (message.length() > 0 && rating == 0) {
            g.setColor(Theme.MATCHA);
            g.drawString(message, 660, 172);
        } else {
            g.setColor(Theme.MUTED);
            g.drawString(rating == 0 ? "Tap a star to start" : rating + " out of 5", 660, 172);
        }
        if (open > 0) {
            Graphics2D form = appear(g, open, 14);
            form.clipRect(LIST_X, 96, LIST_WIDTH, height);
            nameBox.draw(form);
            reviewBox.draw(form);
            submitButton.draw(form);
            if (message.length() > 0 && rating > 0) {
                form.setFont(Theme.BODY_BOLD);
                form.setColor(messageIsError ? Theme.TOMATO : Theme.MATCHA);
                drawWrapped(form, message, 600, 373, 428, 19);
            }
            form.dispose();
        }
        return 96 + height + 20;
    }

    private void drawReviewList(Graphics2D g, int y) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy");
        int shown = 0;
        for (Review review : app.getReviews().getSorted()) {
            if (filter != 0 && review.getRating() != filter) continue;
            g.setFont(Theme.BODY);
            int text = lines(g, review.getText(), TEXT_WIDTH) * 22;
            int reply = 0;
            if (review.hasResponse()) {
                reply = 44 + lines(g, review.getResponse(), TEXT_WIDTH - 28) * 20;
            }
            int height = 90 + text + (reply > 0 ? reply + 12 : 0);
            boolean onScreen = y - getScroll() < getHeight() - 30;
            double in = reveal("review" + filter + "-" + review.getId(), onScreen, Math.min(shown, 4) * 0.07);
            if (in > 0 && y + height > getScroll() - 30 && y < getScroll() + getHeight() + 30) {
                Graphics2D card = appear(g, in, 30);
                drawReview(card, review, dateFormat, y, height, reply);
                card.dispose();
            }
            y += height + 16;
            shown++;
        }
        if (shown == 0) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.MUTED);
            g.drawString(filter == 0 ? "No reviews yet. Be the first." : "No " + filter + "-star reviews yet.",
                    LIST_X + 24, y + 32);
            y += 60;
        }
        setContentHeight(y + 12);
    }

    private void drawReview(Graphics2D g, Review review, SimpleDateFormat dateFormat, int y, int height, int reply) {
        Theme.card(g, LIST_X, y, LIST_WIDTH, height);
        g.setColor(AVATARS[Math.floorMod(review.getUsername().hashCode(), AVATARS.length)]);
        g.fillOval(424, y + 20, 40, 40);
        g.setColor(Theme.WHITE);
        g.setFont(Theme.HEADING);
        String initial = review.getUsername().substring(0, 1).toUpperCase();
        g.drawString(initial, 444 - g.getFontMetrics().stringWidth(initial) / 2, y + 47);
        g.setColor(Theme.INK);
        g.setFont(Theme.BODY_BOLD);
        g.drawString(review.getUsername(), 478, y + 37);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(dateFormat.format(new Date(review.getTime())), 478, y + 56);
        drawStars(g, 932, y + 40, review.getRating(), 8);
        g.setFont(Theme.BODY);
        g.setColor(Theme.INK_SOFT);
        int below = drawWrapped(g, review.getText(), 424, y + 90, TEXT_WIDTH, 22);
        if (review.hasResponse()) {
            g.setColor(Theme.MIST);
            g.fillRoundRect(424, below - 6, TEXT_WIDTH, reply, 18, 18);
            g.setColor(Theme.MATCHA);
            g.setFont(Theme.SMALL_BOLD);
            g.drawString("From the truck", 438, below + 16);
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            drawWrapped(g, review.getResponse(), 438, below + 40, TEXT_WIDTH - 28, 20);
        }
    }

    /** How many lines drawWrapped will use for this text in the current font. */
    private static int lines(Graphics2D g, String text, int width) {
        int count = 1;
        String line = "";
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(test) > width && line.length() > 0) {
                count++;
                line = word;
            } else {
                line = test;
            }
        }
        return count;
    }

    private void focusOn(TextBox box) {
        nameBox.setFocused(box == nameBox);
        reviewBox.setFocused(box == reviewBox);
    }

    private void submit() {
        if (rating == 0) {
            message = "Pick a star rating first.";
            messageIsError = true;
            return;
        }
        if (nameBox.getText().trim().length() < 2) {
            message = "Add your name.";
            messageIsError = true;
            return;
        }
        if (reviewBox.getText().trim().length() < 4) {
            message = "Write a few words so others know what you thought.";
            messageIsError = true;
            return;
        }
        app.getReviews().addReview(FileHelper.clean(nameBox.getText()), rating, reviewBox.getText().trim());
        message = "Thanks. Your review is posted.";
        messageIsError = false;
        rating = 0;
        filter = 0;
        reviewBox.clear();
        reviewBox.setFocused(false);
        showForm();
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        if (handleHeaderClick(x, e.getY())) return;
        for (int i = 0; i < 5; i++) {
            if (barRows[i].contains(x, e.getY())) {
                filter = filter == 5 - i ? 0 : 5 - i;
                resetReveals("review");
                scrollTo(0);
                repaint();
                return;
            }
        }
        if (filter != 0 && allLink.contains(x, e.getY())) {
            filter = 0;
            resetReveals("review");
            scrollTo(0);
            repaint();
            return;
        }
        int y = pageY(e);
        if (submitButton.contains(x, y)) {
            submit();
        } else {
            if (nameBox.contains(x, y)) focusOn(nameBox);
            if (reviewBox.contains(x, y)) focusOn(reviewBox);
            for (int i = 0; i < 5; i++) {
                if (starBoxes[i].contains(x, y)) {
                    rating = i + 1;
                    message = "";
                    showForm();
                    focusOn(nameBox.getText().length() == 0 ? nameBox : reviewBox);
                }
            }
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        submitButton.setPressed(submitButton.contains(e.getX(), pageY(e)));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        submitButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyTyped(KeyEvent e) {
        nameBox.keyTyped(e);
        reviewBox.keyTyped(e);
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_DOWN) scrollBy(200);
        if (e.getKeyCode() == KeyEvent.VK_UP) scrollBy(-200);
        if (e.getKeyCode() == KeyEvent.VK_TAB && rating > 0) {
            focusOn(nameBox.isFocused() ? reviewBox : nameBox);
        }
        nameBox.keyPressed(e);
        reviewBox.keyPressed(e);
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
