/** A customer review. The business can attach one response to it. */
public class Review {
    private int id;
    private String username;
    private int rating;
    private String text;
    private String response;
    private long time;

    public Review(int id, String username, int rating, String text, long time) {
        this(id, username, rating, text, "", time);
    }

    public Review(int id, String username, int rating, String text, String response, long time) {
        this.id = id;
        this.username = username;
        this.rating = Math.max(1, Math.min(5, rating));
        this.text = text;
        this.response = response;
        this.time = time;
    }

    public boolean hasResponse() {
        return response != null && response.length() > 0;
    }

    public String toFileLine() {
        return id + "|" + username + "|" + rating + "|" + time + "|" + FileHelper.clean(text) + "|"
                + FileHelper.clean(response);
    }

    public static Review fromFileLine(String line) {
        String[] p = line.split("\\|", -1);
        return new Review(Integer.parseInt(p[0]), p[1], Integer.parseInt(p[2]), p[4], p[5], Long.parseLong(p[3]));
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public int getRating() { return rating; }
    public String getText() { return text; }
    public String getResponse() { return response; }
    public long getTime() { return time; }

    public void setResponse(String response) {
        this.response = response;
    }
}
