import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

/** Business side: step through reviews from highest to lowest rating and reply to them. */
public class ReviewDeskPanel extends BusinessPanel implements MouseListener, KeyListener {
    private ArrayList<Review> sorted = new ArrayList<Review>();
    private int index;
    private BobaButton prevButton = new BobaButton("Previous", 380, 610, 140, 46, Theme.INK, Theme.WHITE);
    private BobaButton nextButton = new BobaButton("Next", 532, 610, 140, 46, Theme.INK, Theme.WHITE);
    private TextBox responseBox = new TextBox("Write a reply the customer will see", 380, 440, 680, 100, 240);
    private BobaButton saveButton = new BobaButton("Save reply", 880, 610, 180, 46);
    private ChipButton[] jumpChips = new ChipButton[5];
    private String message = "";

    public ReviewDeskPanel(BobaApp app) {
        super(app);
        for (int i = 0; i < 5; i++) {
            jumpChips[i] = new ChipButton((5 - i) + (i == 4 ? " star" : " stars"), 30, 300 + i * 44, 80, Theme.RED);
        }
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        sorted = app.getReviews().getSorted();
        index = Math.min(index, Math.max(0, sorted.size() - 1));
        Review fromAlert = app.takeReviewToOpen();     // sent here by a "needs a reply" alert
        if (fromAlert != null && sorted.contains(fromAlert)) index = sorted.indexOf(fromAlert);
        loadResponse();
    }

    private void loadResponse() {
        message = "";
        if (sorted.size() > 0) {
            responseBox.setText(sorted.get(index).getResponse());
            responseBox.setFocused(true);
        }
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_REVIEWS);
        ReviewManager reviews = app.getReviews();

        // left column: rating breakdown pulled from the TreeMap groups
        g.setColor(Theme.MIST);
        g.fillRect(0, 64, 330, getHeight());
        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString(String.format("%.1f", reviews.getAverage()), 30, 160);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("average from " + sorted.size() + " reviews", 30, 184);
        g.drawString("Jump to a rating:", 30, 280);
        int most = 1;
        for (int r = 1; r <= 5; r++) most = Math.max(most, reviews.countFor(r));
        for (int i = 0; i < 5; i++) {
            int rating = 5 - i;
            jumpChips[i].setEnabled(reviews.countFor(rating) > 0);
            jumpChips[i].setSelected(sorted.size() > 0 && sorted.get(index).getRating() == rating);
            jumpChips[i].draw(g);
            g.setColor(Theme.LINE);
            g.fillRect(122, 312 + i * 44, 150, 8);
            g.setColor(Theme.RED);
            g.fillRect(122, 312 + i * 44, 150 * reviews.countFor(rating) / most, 8);
            g.setColor(Theme.INK_SOFT);
            g.drawString(String.valueOf(reviews.countFor(rating)), 282, 320 + i * 44);
        }

        if (sorted.size() == 0) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            g.drawString("No reviews yet.", 380, 130);
            return;
        }
        Review review = sorted.get(index);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("Review " + (index + 1) + " of " + sorted.size() + "  \u00b7  sorted highest rating first", 380, 112);
        ReviewPanel.drawStars(g, 380, 146, review.getRating(), 13);
        g.setFont(Theme.HEADING);
        g.setColor(Theme.INK);
        g.drawString(review.getUsername(), 540, 154);
        g.setFont(Theme.SMALL);
        g.setColor(Theme.MUTED);
        g.drawString(new SimpleDateFormat("MMMM d, yyyy 'at' h:mm a").format(new Date(review.getTime())), 540, 174);
        g.setFont(Theme.LEAD.deriveFont(22f));
        g.setColor(Theme.INK);
        drawWrapped(g, "\u201c" + review.getText() + "\u201d", 380, 226, 660, 30);

        g.setFont(Theme.SMALL_BOLD);
        g.setColor(Theme.INK_SOFT);
        g.drawString(review.hasResponse() ? "YOUR REPLY (EDIT AND SAVE TO CHANGE IT)" : "REPLY", 380, 430);
        responseBox.draw(g);
        prevButton.setEnabled(index > 0);
        nextButton.setEnabled(index < sorted.size() - 1);
        prevButton.draw(g);
        nextButton.draw(g);
        saveButton.draw(g);
        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.MATCHA);
            g.drawString(message, 380, 580);
        }
    }

    private void move(int newIndex) {
        if (newIndex >= 0 && newIndex < sorted.size()) {
            index = newIndex;
            loadResponse();
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        int x = e.getX();
        int y = e.getY();
        if (handleHeaderClick(x, y)) return;
        if (prevButton.contains(x, y)) move(index - 1);
        if (nextButton.contains(x, y)) move(index + 1);
        for (int i = 0; i < 5; i++) {
            if (jumpChips[i].contains(x, y)) {
                for (int j = 0; j < sorted.size(); j++) {
                    if (sorted.get(j).getRating() == 5 - i) {
                        move(j);
                        break;
                    }
                }
            }
        }
        if (responseBox.contains(x, y)) responseBox.setFocused(true);
        if (saveButton.contains(x, y) && sorted.size() > 0) {
            app.getReviews().respond(sorted.get(index), responseBox.getText().trim());
            message = "Reply saved. Customers see it under the review.";
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        prevButton.setPressed(prevButton.contains(e.getX(), e.getY()));
        nextButton.setPressed(nextButton.contains(e.getX(), e.getY()));
        saveButton.setPressed(saveButton.contains(e.getX(), e.getY()));
        repaint();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        prevButton.setPressed(false);
        nextButton.setPressed(false);
        saveButton.setPressed(false);
        repaint();
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyTyped(KeyEvent e) {
        responseBox.keyTyped(e);
        repaint();
    }

    /** Page Up / Page Down step through reviews while the reply box keeps the other keys. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_PAGE_DOWN) move(index + 1);
        else if (e.getKeyCode() == KeyEvent.VK_PAGE_UP) move(index - 1);
        else responseBox.keyPressed(e);
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
