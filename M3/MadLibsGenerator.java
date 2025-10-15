package M3;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/*
Challenge 3: Mad Libs Generator (Randomized Stories)
-----------------------------------------------------
- Load a **random** story from the "stories" folder
- Extract **each line** into a collection (i.e., ArrayList)
- Prompts user for each placeholder (i.e., <adjective>) 
    - Any word the user types is acceptable, no need to verify if it matches the placeholder type
    - Any placeholder with underscores should display with spaces instead
- Replace placeholders with user input (assign back to original slot in collection)
*/

public class MadLibsGenerator extends BaseClass {
    private static final String STORIES_FOLDER = "M3/stories";
    private static String ucid = "syv4"; // <-- change to your ucid

    public static void main(String[] args) {
        printHeader(ucid, 3, "Objective: Implement a Mad Libs generator that replaces placeholders dynamically.");

        Scanner scanner = new Scanner(System.in);
        File folder = new File(STORIES_FOLDER);

        if (!folder.exists() || !folder.isDirectory() || folder.listFiles().length == 0) {
            System.out.println("Error: No stories found in the 'stories' folder.");
            printFooter(ucid, 3);
            scanner.close();
            return;
        }
        List<String> lines = new ArrayList<>();
        // Start edits
        // syv4 10-15-2025
        // Load a random story file
        File[] files = folder.listFiles();
        Random random = new Random();
        File randomFile = files[random.nextInt(files.length)];

        // Parse the story lines into the list
        try (Scanner fileScanner = new Scanner(randomFile)) {
            while (fileScanner.hasNextLine()) {
                lines.add(fileScanner.nextLine());
            }
        } catch (Exception e) {
            System.out.println("Error reading the story file.");
            printFooter(ucid, 3);
            scanner.close();
            return;
        }

        // Iterate through the lines and handle placeholders
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            List<String> placeholders = extractPlaceholders(line);

            // Prompt the user for each placeholder
            for (String placeholder : placeholders) {
                System.out.print("Enter a(n) " + placeholder.replace("_", " ") + ": ");
                String userInput = scanner.nextLine().trim();

                // Replace the placeholder with the user's input
                line = line.replace("<" + placeholder + ">", userInput);
            }

            // Update the line in the list
            lines.set(i, line);
        }

        // End edits

        // Print the completed story
        System.out.println("\nYour Completed Mad Libs Story:\n");
        StringBuilder finalStory = new StringBuilder();
        for (String line : lines) {
            finalStory.append(line).append("\n");
        }
        System.out.println(finalStory.toString());

        printFooter(ucid, 3);
        scanner.close();
    }

    // Helper method to extract placeholders from a line
    private static List<String> extractPlaceholders(String line) {
        List<String> placeholders = new ArrayList<>();
        int start = line.indexOf("<");
        while (start != -1) {
            int end = line.indexOf(">", start);
            if (end != -1) {
                String placeholder = line.substring(start + 1, end);
                placeholders.add(placeholder);
                start = line.indexOf("<", end);
            } else {
                break;
            }
        }
        return placeholders;
    }
}
