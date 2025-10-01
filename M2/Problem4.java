package M2;

public class Problem4 extends BaseClass {
    private static String[] array1 = { "hello world!", "java programming", "special@#$%^&characters", "numbers 123 456",
            "mIxEd CaSe InPut!" };
    private static String[] array2 = { "hello world", "java programming", "this is a title case test",
            "capitalize every word", "mixEd CASE input" };
    private static String[] array3 = { "  hello   world  ", "java    programming  ",
            "  extra    spaces  between   words   ",
            "      leading and trailing spaces      ", "multiple      spaces" };
    private static String[] array4 = { "hello world", "java programming", "short", "a", "even" };

    private static void transformText(String[] arr, int arrayNumber) {
        // Only make edits between the designated "Start" and "End" comments
        printArrayInfoBasic(arr, arrayNumber);

        // Challenge 1: Remove non-alphanumeric characters except spaces
        // Challenge 2: Convert text to Title Case
        // Challenge 3: Trim leading/trailing spaces and remove duplicate spaces
        // Result 1-3: Assign final phrase to `placeholderForModifiedPhrase`
        // Challenge 4 (extra credit): Extract up to middle 3 characters when possible (beginning starts at middle of phrase excluding the first and last characters),
        // assign to 'placeholderForMiddleCharacters'
        
        // if not enough characters assign "Not enough characters"
 
        // Step 1: sketch out plan using comments (include ucid and date)
        // Step 2: Add/commit your outline of comments (required for full credit)
        // Step 3: Add code to solve the problem (add/commit as needed)
        String placeholderForModifiedPhrase = "";
        String placeholderForMiddleCharacters = "";
        
        for(int i = 0; i <arr.length; i++){
            // Start Solution Edits
            
            // syv4 09/30/2025
            // Step 1: Use String.replaceAll("[^A-Za-z0-9 ]", "") to remove non-alphanumeric characters, using ... to preserve spaces
            // Step 2: use toLowerCase + per-word capitalization to make text title case
            // Step 3: Use trim() to remove spaces at beginning and end, using ... to remove duplicate spaces
            // Step 4: Assigning result to placeholderForModifiedPhrase
        
        String raw = arr[i];
        String cleaned = raw.replaceAll("[^A-Za-z0-9 ]", ""); // keep letters/digits/spaces
        cleaned = cleaned.trim().replaceAll("\\s+", " ");     // collapse spaces and trim

        String[] words = cleaned.toLowerCase().split(" ");
        StringBuilder sb = new StringBuilder();
        for (int w = 0; w < words.length; w++) {
            String word = words[w];
            if (word.length() > 0) {
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) sb.append(word.substring(1));
            }
            if (w < words.length - 1) sb.append(" ");
        }
        placeholderForModifiedPhrase = sb.toString().trim();

            // Step 5: Use length()/2 to determine middle
            // Step 6: Use substring(start, end) to get up to the middle 3 characters
            // Step 7: Use bounds clamping to enure the middle characters exclude first and last of word/phrase
            // Step 8: Assigning to placeholderForMiddleCharacters
        if (placeholderForModifiedPhrase.length() < 3) {
            placeholderForMiddleCharacters = "Not enough characters";
        } else {
            int len = placeholderForModifiedPhrase.length();
            int start = len / 2;                          // begin at middle
            start = Math.min(Math.max(1, start), len - 2); // clamp to exclude first (0) and last (len-1)
            int end = Math.min(start + 3, len - 1);        // up to 3 chars, still exclude last
            String mid = (end > start) ? placeholderForModifiedPhrase.substring(start, end) : "";
            placeholderForMiddleCharacters = mid.isEmpty() ? "Not enough characters" : mid;
        }

        System.out.println(String.format("Index[%d] \"%s\" | Middle: \"%s\"",i, placeholderForModifiedPhrase, placeholderForMiddleCharacters));
        // End Solution Edits
        }
       
        System.out.println("\n______________________________________");
    }

    public static void main(String[] args) {
        final String ucid = "syv4"; // <-- change to your UCID
        // No edits below this line
        printHeader(ucid, 4);

        transformText(array1, 1);
        transformText(array2, 2);
        transformText(array3, 3);
        transformText(array4, 4);
        printFooter(ucid, 4);
    }

}