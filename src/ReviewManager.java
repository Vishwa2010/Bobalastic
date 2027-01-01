import java.util.ArrayList;
import java.util.PriorityQueue;
import java.util.Collections;
import java.util.TreeMap;

/**
 * Reviews grouped by star rating in a TreeMap that sorts keys from 5 down to 1,
 * so the business can walk through them from highest to lowest.
 */
public class ReviewManager {
    private TreeMap<Integer, ArrayList<Review>> reviewsByRating =
            new TreeMap<Integer, ArrayList<Review>>(Collections.reverseOrder());
    private int nextId = 1;

    public ReviewManager() {
        for (String line : FileHelper.readLines("reviews.txt")) {
            try {
                Review review = Review.fromFileLine(line);
                addToMap(review);
                nextId = Math.max(nextId, review.getId() + 1);
            } catch (RuntimeException e) {
                System.out.println("Skipped a review line that could not be read.");
            }
        }
    }

    private void addToMap(Review review) {
        if (!reviewsByRating.containsKey(review.getRating())) {
            reviewsByRating.put(review.getRating(), new ArrayList<Review>());
        }
        reviewsByRating.get(review.getRating()).add(review);
    }

    public Review addReview(String username, int rating, String text) {
        Review review = new Review(nextId++, username, rating, FileHelper.clean(text), System.currentTimeMillis());
        addToMap(review);
        FileHelper.appendLine("reviews.txt", review.toFileLine());
        return review;
    }

    /** Every review, highest rating first, newest first inside each rating. */
    public ArrayList<Review> getSorted() {
        ArrayList<Review> result = new ArrayList<Review>();
        for (Integer rating : reviewsByRating.keySet()) {
            ArrayList<Review> group = reviewsByRating.get(rating);
            for (int i = group.size() - 1; i >= 0; i--) {
                result.add(group.get(i));
            }
        }
        return result;
    }

    /**
     * Reviews with no reply yet. They go into a PriorityQueue (ordered by ReplyAlert.compareTo), so the
     * lowest star rating comes out first, and the oldest review first among the same rating.
     */
    public ArrayList<ReplyAlert> getNeedingReply() {
        PriorityQueue<ReplyAlert> queue = new PriorityQueue<ReplyAlert>();
        for (Integer rating : reviewsByRating.keySet()) {
            for (Review review : reviewsByRating.get(rating)) {
                if (!review.hasResponse()) queue.add(new ReplyAlert(review));
            }
        }
        ArrayList<ReplyAlert> sorted = new ArrayList<ReplyAlert>();
        while (!queue.isEmpty()) {
            sorted.add(queue.poll());
        }
        return sorted;
    }

    public int countFor(int rating) {
        ArrayList<Review> group = reviewsByRating.get(rating);
        return group == null ? 0 : group.size();
    }

    public double getAverage() {
        int count = 0;
        int sum = 0;
        for (Integer rating : reviewsByRating.keySet()) {
            count += reviewsByRating.get(rating).size();
            sum += rating * reviewsByRating.get(rating).size();
        }
        return count == 0 ? 0 : (double) sum / count;
    }

    public void respond(Review review, String response) {
        review.setResponse(FileHelper.clean(response));
        save();
    }

    public void save() {
        ArrayList<String> lines = new ArrayList<String>();
        for (Integer rating : reviewsByRating.keySet()) {
            for (Review review : reviewsByRating.get(rating)) {
                lines.add(review.toFileLine());
            }
        }
        FileHelper.writeLines("reviews.txt", lines);
    }
}
