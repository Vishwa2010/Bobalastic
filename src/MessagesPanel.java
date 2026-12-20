import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

/** Business side: messages customers sent from the contact page. */
public class MessagesPanel extends BusinessPanel implements MouseListener, KeyListener {
    private ArrayList<String[]> messages = new ArrayList<String[]>();

    public MessagesPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        messages = MessageStore.newestFirst();
    }

    @Override
    protected int overlayHeight() {
        return HEADER;
    }

    @Override
    protected void drawOverlay(Graphics2D g) {
        drawHeader(g, BobaApp.BIZ_MESSAGES);
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        g.setColor(Theme.INK);
        g.setFont(Theme.TITLE);
        g.drawString("Messages", 30, 116);
        if (messages.isEmpty()) {
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            g.drawString("No messages yet.", 30, 160);
        }
        SimpleDateFormat date = new SimpleDateFormat("MMM d, h:mm a");
        int y = 164;
        for (String[] m : messages) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.INK);
            g.drawString(m[1] + "  (" + m[2] + ")", 30, y);
            g.setFont(Theme.SMALL);
            g.setColor(Theme.MUTED);
            drawRight(g, date.format(new Date(Long.parseLong(m[0]))), 1060, y);
            g.setFont(Theme.BODY);
            g.setColor(Theme.INK_SOFT);
            y = drawWrapped(g, m[3], 30, y + 26, 1030, 21);
            g.setColor(Theme.LINE);
            g.drawLine(30, y - 6, 1060, y - 6);
            y += 30;
        }
        setContentHeight(y);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        handleHeaderClick(e.getX(), e.getY());
    }

    @Override
    public void mousePressed(MouseEvent e) { }

    @Override
    public void mouseReleased(MouseEvent e) { }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_DOWN) scrollBy(200);
        if (e.getKeyCode() == KeyEvent.VK_UP) scrollBy(-200);
    }

    @Override
    public void keyTyped(KeyEvent e) { }

    @Override
    public void keyReleased(KeyEvent e) { }
}
