import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.Path2D;

/** A message form anyone can use. Sending swaps the form for a drawn check mark. */
public class ContactPanel extends CustomerPanel implements MouseListener, KeyListener {
    private static final String[] TOPICS = {"Question", "Feedback", "Idea"};

    private TextBox nameBox = new TextBox("Your name", 520, 234, 250, 52, 40);
    private TextBox emailBox = new TextBox("you@example.com", 790, 234, 262, 52, 60);
    private TextBox messageBox = new TextBox("What would you like to tell us?", 520, 326, 532, 210, 240);
    private TextBox[] boxes = {nameBox, emailBox, messageBox};
    private ChipButton[] topics = new ChipButton[TOPICS.length];
    private BobaButton sendButton = new BobaButton("Send message", 520, 562, 532, 56);
    private BobaButton anotherButton = new BobaButton("Send another", 694, 500, 184, 52, Theme.INK, Theme.WHITE);
    private LinkButton copyLink = new LinkButton("Copy number", 54, 536, Theme.WHITE);
    private String copied = "";
    private BobaButton storesButton = new BobaButton("Find a store", 56, 610, 170, 52, Theme.WHITE, Theme.INK);
    private String topic = TOPICS[0];
    private String note = "";
    private String sentName = "";       // set once a message has gone, which shows the thank you
    private long sentAt;

    public ContactPanel(BobaApp app) {
        super(app);
        copyLink.setHoverColor(Theme.WHITE);
        copyLink.setLineColor(Theme.WHITE);
        for (int i = 0; i < TOPICS.length; i++) {
            topics[i] = new ChipButton(TOPICS[i], 520 + i * 108, 166, 100);
        }
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        topic = TOPICS[0];
        startOver();
    }

    private void startOver() {
        note = "";
        sentName = "";
        for (TextBox box : boxes) {
            box.clear();
            box.setFocused(false);
        }
        nameBox.setFocused(true);
        showForm(true);
    }

    private void showForm(boolean show) {
        for (TextBox box : boxes) box.setVisible(show);
        for (ChipButton chip : topics) chip.setVisible(show);
        sendButton.setVisible(show);
        anotherButton.setVisible(!show);
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        drawHeader(g, BobaApp.CONTACT);
        setContentHeight(Theme.HEIGHT);
        drawPanel(g);
        if (sentName.length() > 0) {
            drawSent(g);
            return;
        }
        Graphics2D form = appear(g, reveal("form", true, 0.1), 40);
        form.setColor(Theme.INK);
        form.setFont(Theme.TITLE);
        form.drawString("Send us a message", 520, 132);
        for (ChipButton chip : topics) {
            chip.setSelected(chip.getLabel().equals(topic));
            chip.draw(form);
        }
        form.setFont(Theme.SMALL_BOLD);
        form.setColor(Theme.INK_SOFT);
        form.drawString("Name", 520, 226);
        form.drawString("Email", 790, 226);
        form.drawString("Message", 520, 318);
        form.setColor(Theme.MUTED);
        drawRight(form, messageBox.getText().length() + " / 240", 1052, 318);
        for (TextBox box : boxes) box.draw(form);
        sendButton.draw(form);
        if (note.length() > 0) {
            form.setFont(Theme.BODY_BOLD);
            form.setColor(Theme.TOMATO);
            form.drawString(note, 520, 650);
        }
        form.dispose();
    }

    /** The red side of the page. */
    private void drawPanel(Graphics2D g) {
        g.setColor(Theme.RED);
        g.fillRect(0, 0, 450, getHeight());
        Graphics2D words = appear(g, reveal("words", true, 0), 50);
        words.setColor(Theme.WHITE);
        words.setFont(Theme.DISPLAY);
        words.drawString("Contact us", 56, 148);
        words.setFont(Theme.LEAD);
        drawWrapped(words, "Questions, advice and ideas are all welcome. The team reads every message.",
                56, 196, 330, 29);
        words.dispose();

        Store store = app.getStore();
        g.setColor(Theme.WHITE);
        g.setFont(Theme.BODY_BOLD);
        g.drawString(store == null ? "Pick a store to get its phone number." : "Call " + store.getTitle(), 56, 470);
        copyLink.setVisible(store != null);
        if (store != null) {
            g.setFont(Theme.TITLE);
            g.drawString(store.getPhone(), 56, 520);
            copyLink.setLabel(store.getPhone().equals(copied) ? "Copied" : "Copy number");
            copyLink.draw(g);
        }
        storesButton.draw(g);
    }

    private void drawSent(Graphics2D g) {
        double t = (System.nanoTime() - sentAt) / 1e9;
        if (t < 1.2) keepMoving();
        double circle = 1 - Math.pow(1 - Math.min(1, t / 0.4), 3);
        int r = (int) (70 * circle);
        g.setColor(Theme.MATCHA);
        g.fillOval(786 - r, 270 - r, r * 2, r * 2);

        double tick = Math.max(0, Math.min(1, (t - 0.3) / 0.35));     // the check mark draws itself
        if (tick > 0) {
            Path2D check = new Path2D.Double();
            check.moveTo(754, 272);
            double first = Math.min(1, tick / 0.4);
            check.lineTo(754 + 22 * first, 272 + 22 * first);
            if (tick > 0.4) {
                double second = (tick - 0.4) / 0.6;
                check.lineTo(776 + 44 * second, 294 - 46 * second);
            }
            g.setColor(Theme.WHITE);
            g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(check);
            g.setStroke(new BasicStroke(1f));
        }
        Graphics2D words = appear(g, reveal("sent" + sentAt, true, 0.35), 30);
        words.setColor(Theme.INK);
        words.setFont(Theme.TITLE);
        String line = "Thanks, " + sentName + "!";
        words.drawString(line, 786 - words.getFontMetrics().stringWidth(line) / 2, 408);
        words.setFont(Theme.LEAD);
        words.setColor(Theme.INK_SOFT);
        line = "Your message was sent to the team.";
        words.drawString(line, 786 - words.getFontMetrics().stringWidth(line) / 2, 446);
        words.dispose();
        anotherButton.draw(g);
    }

    private void send() {
        String name = nameBox.getText().trim();
        String email = emailBox.getText().trim();
        String text = messageBox.getText().trim();
        if (name.length() < 2) {
            note = "Tell us your name.";
        } else if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            note = "Enter an email address we can reply to.";
        } else if (text.length() < 5) {
            note = "Write a short message first.";
        } else {
            MessageStore.add(name, email, "[" + topic + "] " + text);
            sentName = name;
            sentAt = System.nanoTime();
            note = "";
            showForm(false);
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (handleHeaderClick(e.getX(), e.getY())) return;
        int x = e.getX();
        int y = pageY(e);
        Store store = app.getStore();
        if (store != null && copyLink.contains(x, y)) {
            copied = store.getPhone();
            copy(copied);
            repaint();
            return;
        }
        if (storesButton.contains(x, y)) {
            app.show(BobaApp.STORES);
            return;
        }
        if (anotherButton.contains(x, y)) {
            startOver();
        } else if (sendButton.contains(x, y)) {
            send();
        } else {
            for (ChipButton chip : topics) {
                if (chip.contains(x, y)) topic = chip.getLabel();
            }
            for (TextBox box : boxes) box.setFocused(box.contains(x, y));
        }
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        sendButton.setPressed(sendButton.contains(e.getX(), pageY(e)));
        storesButton.setPressed(storesButton.contains(e.getX(), pageY(e)));
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        sendButton.setPressed(false);
        storesButton.setPressed(false);
    }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyTyped(KeyEvent e) {
        for (TextBox box : boxes) box.keyTyped(e);
        repaint();
    }

    /** Tab moves between boxes; Enter sends. */
    @Override
    public void keyPressed(KeyEvent e) {
        if (sentName.length() > 0) return;
        if (e.getKeyCode() == KeyEvent.VK_TAB) {
            int focused = -1;
            for (int i = 0; i < boxes.length; i++) {
                if (boxes[i].isFocused()) focused = i;
            }
            for (TextBox box : boxes) box.setFocused(false);
            boxes[(focused + 1) % boxes.length].setFocused(true);
        } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
            send();
        } else {
            for (TextBox box : boxes) box.keyPressed(e);
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
