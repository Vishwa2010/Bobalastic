import java.util.ArrayList;

/** Messages sent from the contact page, saved in Data/messages.txt as time|name|email|message. */
public class MessageStore {
    public static void add(String name, String email, String text) {
        FileHelper.appendLine("messages.txt", System.currentTimeMillis() + "|" + FileHelper.clean(name) + "|"
                + FileHelper.clean(email) + "|" + FileHelper.clean(text));
    }

    /** Newest first. Each entry is {time, name, email, message}. */
    public static ArrayList<String[]> newestFirst() {
        ArrayList<String[]> result = new ArrayList<String[]>();
        for (String line : FileHelper.readLines("messages.txt")) {
            String[] parts = line.split("\\|", -1);
            if (parts.length == 4) result.add(0, parts);
        }
        return result;
    }
}
