/** A TextBox that shows dots instead of the characters typed, unless asked to show them. */
public class PasswordBox extends TextBox {
    private boolean revealed;

    public PasswordBox(String placeholder, int x, int y, int width) {
        super(placeholder, x, y, width, 48, 40);
    }

    public void reveal(boolean revealed) { this.revealed = revealed; }
    public boolean isRevealed() { return revealed; }

    @Override
    protected String getShownText() {
        if (revealed) return text.toString();
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            dots.append('\u2022');
        }
        return dots.toString();
    }
}
