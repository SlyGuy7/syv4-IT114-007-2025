package M3;

/*
Challenge 2: Simple Slash Command Handler
-----------------------------------------
- Accept user input as slash commands
  - "/greet <name>" → Prints "Hello, <name>!"
  - "/roll <num>d<sides>" → Roll <num> dice with <sides> and returns a single outcome as "Rolled <num>d<sides> and got <result>!"
  - "/echo <message>" → Prints the message back
  - "/quit" → Exits the program
- Commands are case-insensitive
- Print an error for unrecognized commands
- Print errors for invalid command formats (when applicable)
- Capture 3 variations of each command except "/quit"
*/

import java.util.Scanner;
import java.util.Random;

public class SlashCommandHandler extends BaseClass {
    private static String ucid = "syv4"; // <-- change to your UCID

    public static void main(String[] args) {
        printHeader(ucid, 2, "Objective: Implement a simple slash command parser.");

        Scanner scanner = new Scanner(System.in);

        // Can define any variables needed here

        // Start an infinite loop to capture and handle commands
        while (true) {
            System.out.print("Enter command: ");
            String command = scanner.nextLine().trim().toLowerCase(); // Get and process the input

            // check if greet
            //// process greet
            if (command.startsWith("/greet ")) {
                String name = command.substring(7).trim();
                if (name.isEmpty()) {
                    System.out.println("Error: Please provide a name.");
                } else {
                    System.out.println("Hello, " + name + "!");
                }
            }
            // check if roll
            //// process roll
            else if (command.startsWith("/roll ")) {
                try {
                    String[] parts = command.substring(6).split("d");
                    int numDice = Integer.parseInt(parts[0]);
                    int sides = Integer.parseInt(parts[1]);
                    if (numDice <= 0 || sides <= 0) {
                        System.out.println("Error: Please provide valid positive numbers for dice and sides.");
                    } else {
                        Random rand = new Random();
                        int result = 0;
                        for (int i = 0; i < numDice; i++) {
                            result += rand.nextInt(sides) + 1; // Roll the dice and add to result
                        }
                        System.out.println("Rolled " + numDice + "d" + sides + " and got " + result + "!");
                    }
                } catch (Exception e) {
                    System.out.println("Error: Invalid command format. Please use '/roll <num>d<sides>'");
                }
            }
            // check if echo
            //// process echo
            else if (command.startsWith("/echo ")) {
                String message = command.substring(6).trim();
                if (message.isEmpty()) {
                    System.out.println("Error: Please provide a message to echo.");
                } else {
                    System.out.println(message);
                }
            }
            // check if quit
            //// process quit
            else if (command.equals("/quit")) {
                System.out.println("Exiting program...");
                break;
            }
            // handle invalid commnads
            else {
                System.out.println("Error: Unrecognized command. Please try again.");
            }
      }

        printFooter(ucid, 2);
        scanner.close();
    }
}
