import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

/**
 * The lock on the staff side. Customers never sign in. Only the SHA-256 hash of the
 * staff passcode is in the program, so the passcode itself is never stored.
 */
public class LoginPanel extends BasePanel implements MouseListener, KeyListener {
    private static final String STAFF_HASH = "67221ebeb8c7aa4b24d3a902476c16fe24dd15df2899d314f8e08bb7141c4a7f";

    private PasswordBox passBox = new PasswordBox("Staff passcode", 360, 340, 380);
    private BobaButton loginButton = new BobaButton("Open staff side", 360, 412, 380, 52, Theme.INK, Theme.WHITE);
    private LinkButton backLink = new LinkButton("Back to the site", 360, 500, Theme.INK_SOFT);
    private String message = "";

    public LoginPanel(BobaApp app) {
        super(app);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        passBox.clear();
        passBox.setFocused(true);
        message = "";
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString("Staff only", 360, 270);
        g.setFont(Theme.BODY);
        g.setColor(Theme.MUTED);
        g.drawString("Enter the passcode to see orders, stock and sales.", 360, 304);
        passBox.draw(g);
        loginButton.draw(g);
        backLink.draw(g);
        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.TOMATO);
            g.drawString(message, 360, 400);
        }
    }

    private void submit() {
        if (PasswordUtil.hashPassword(passBox.getText()).equals(STAFF_HASH)) {
            app.show(BobaApp.BIZ_QUEUE);
        } else {
            message = "That passcode isn't right.";
            passBox.clear();
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (loginButton.contains(e.getX(), e.getY())) submit();
        else if (backLink.contains(e.getX(), e.getY())) app.show(BobaApp.WELCOME);
        requestFocusInWindow();
        repaint();
    }

    @Override
    public void mousePressed(MouseEvent e) { loginButton.setPressed(loginButton.contains(e.getX(), e.getY())); }

    @Override
    public void mouseReleased(MouseEvent e) { loginButton.setPressed(false); }

    @Override
    public void mouseEntered(MouseEvent e) { }

    @Override
    public void mouseExited(MouseEvent e) { }

    @Override
    public void keyTyped(KeyEvent e) {
        passBox.keyTyped(e);
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) submit();
        else passBox.keyPressed(e);
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
