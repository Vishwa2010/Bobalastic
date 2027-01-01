/**
 * One review that has no reply yet. It implements Comparable so a PriorityQueue hands out the
 * unhappiest customer first (lowest stars), and the one who has waited longest among equals.
 */
public class ReplyAlert implements Comparable<ReplyAlert> {
    private Review review;

    public ReplyAlert(Review review) {
        this.review = review;
    }

    public Review getReview() { return review; }

    @Override
    public int compareTo(ReplyAlert other) {
        int result = Integer.compare(review.getRating(), other.review.getRating());
        if (result == 0) result = Long.compare(review.getTime(), other.review.getTime());   // older first
        if (result == 0) result = Integer.compare(review.getId(), other.review.getId());
        return result;
    }
}
