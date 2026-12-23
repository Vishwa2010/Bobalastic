import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

/**
 * The lock on the staff side. Customers never sign in. Staff give the number of the location they work at
 * and that location's password, and then only see that location's orders and sales. Each store has its own
 * password, so one store's password does not open another store. Only the SHA-256 hashes are saved
 * (Data/store_passwords.txt), so the passwords themselves are never stored.
 */
public class LoginPanel extends BasePanel implements MouseListener, KeyListener {
    private TextBox storeBox = new TextBox("Store number", 360, 326, 380, 48, 6);
    private PasswordBox passBox = new PasswordBox("Store password", 360, 406, 380);
    private BobaButton loginButton = new BobaButton("Open staff side", 360, 486, 380, 52, Theme.INK, Theme.WHITE);
    private LinkButton backLink = new LinkButton("Back to the site", 360, 574, Theme.INK_SOFT);
    private String message = "";

    public LoginPanel(BobaApp app) {
        super(app);
        storeBox.setNumbersOnly(true);
        addMouseListener(this);
        addKeyListener(this);
    }

    @Override
    public void onShow() {
        app.setStaffStore(null);                      // nobody is signed in until the password is right
        storeBox.clear();
        passBox.clear();
        storeBox.setFocused(true);
        passBox.setFocused(false);
        message = "";
    }

    @Override
    protected void drawScreen(Graphics2D g) {
        g.setColor(Theme.INK);
        g.setFont(Theme.DISPLAY);
        g.drawString("Staff only", 360, 270);
        g.setFont(Theme.BODY);
        g.setColor(Theme.MUTED);
        g.drawString("Enter your store number and your store's password to see that location's orders and sales.", 360, 304);
        storeBox.draw(g);
        Store typed = app.getStores().findByNumber(storeBox.getText());
        if (typed != null) {                          // shows which location the number is, so a typo is easy to spot
            g.setFont(Theme.SMALL);
            g.setColor(Theme.INK_SOFT);
            g.drawString(typed.getTitle() + ", " + typed.getCity() + ", " + typed.getState(), 362, 396);
        }
        passBox.draw(g);
        loginButton.draw(g);
        backLink.draw(g);
        if (message.length() > 0) {
            g.setFont(Theme.BODY_BOLD);
            g.setColor(Theme.TOMATO);
            g.drawString(message, 360, 478);
        }
    }

    private void submit() {
        Store store = app.getStores().findByNumber(storeBox.getText());
        if (store == null) {
            message = "There's no location with that store number.";
        } else if (app.getStores().checkPassword(store, passBox.getText())) {
            app.setStaffStore(store);
            app.show(BobaApp.BIZ_QUEUE);
        } else {
            message = "That password isn't right for this store.";
            passBox.clear();
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (loginButton.contains(e.getX(), e.getY())) submit();
        else if (backLink.contains(e.getX(), e.getY())) app.show(BobaApp.WELCOME);
        else if (storeBox.contains(e.getX(), e.getY())) focus(storeBox);
        else if (passBox.contains(e.getX(), e.getY())) focus(passBox);
        requestFocusInWindow();
        repaint();
    }

    /** Typing goes to one box at a time. */
    private void focus(TextBox box) {
        storeBox.setFocused(box == storeBox);
        passBox.setFocused(box == passBox);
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
        storeBox.keyTyped(e);
        passBox.keyTyped(e);
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) submit();
        else if (e.getKeyCode() == KeyEvent.VK_TAB) focus(storeBox.isFocused() ? passBox : storeBox);
        else {
            storeBox.keyPressed(e);
            passBox.keyPressed(e);
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) { }
}
