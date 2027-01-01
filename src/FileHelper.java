import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

/**
 * Reads and writes the .txt files in the Data folder.
 * Every write uses the try-with-resources FileWriter structure from the notes.
 */
public class FileHelper {
    /**
     * Folder that holds the .txt files. Works whether the program is started from the
     * src folder (command line) or from the project folder (IntelliJ, VS Code).
     */
    public static final String DATA_FOLDER = new File("Data").isDirectory() ? "Data/" : "src/Data/";

    /** Reads every non-empty line of a data file. Returns an empty list if the file is missing. */
    public static ArrayList<String> readLines(String fileName) {
        ArrayList<String> lines = new ArrayList<String>();
        File file = new File(DATA_FOLDER + fileName);
        if (!file.exists()) {
            return lines;
        }
        try (Scanner scanner = new Scanner(file, "UTF-8")) {   // UTF-8 so names like Frappé read the same on every computer
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine();
                if (line.trim().length() > 0 && !line.startsWith("#")) {
                    lines.add(line);
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("An error occurred: " + e.getMessage());
        }
        return lines;
    }

    /** Overwrites a data file with the given lines. */
    public static void writeLines(String fileName, ArrayList<String> lines) {
        try (FileWriter writer = new FileWriter(DATA_FOLDER + fileName, java.nio.charset.StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line + "\n");
            }
            System.out.println("Successfully wrote to the file.");
        } catch (IOException e) {
            System.out.println("An error occurred: " + e.getMessage());
        }
    }

    /** Adds one line to the end of a data file by reading it, adding the line and writing it back. */
    public static void appendLine(String fileName, String line) {
        ArrayList<String> lines = readLines(fileName);
        lines.add(line);
        writeLines(fileName, lines);
    }

    /** Removes characters that are used as separators in the data files. */
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("~", "-").replace(";", ",").replace("\n", " ").trim();
    }

    public static String money(double amount) {
        return String.format("$%.2f", amount);
    }
}
