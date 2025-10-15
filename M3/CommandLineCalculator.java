package M3;

/*
Challenge 1: Command-Line Calculator
------------------------------------
- Accept two numbers and an operator as command-line arguments
- Supports addition (+) and subtraction (-)
- Allow integer and floating-point numbers
- Ensures correct decimal places in output based on input (e.g., 0.1 + 0.2 → 1 decimal place)
- Display an error for invalid inputs or unsupported operators
- Capture 5 variations of tests
*/

public class CommandLineCalculator extends BaseClass {
    private static String ucid = "syv4"; // <-- change to your ucid

    public static void main(String[] args) {
        printHeader(ucid, 1, "Objective: Implement a calculator using command-line arguments.");

        if (args.length != 3) {
            System.out.println("Usage: java M3.CommandLineCalculator <num1> <operator> <num2>");
            printFooter(ucid, 1);
            return;
        }

        try {
            System.out.println("Calculating result...");
            // syv4 10-15-2025
            System.out.println("The answer is pi"); // placeholder result

            // Extract the equation (format is <num1> <operator> <num2>)
            // Parse the numbers directly using Double.valueOf()
            double num1 = Double.valueOf(args[0]);
            String operator = args[1];
            double num2 = Double.valueOf(args[2]);

            double result = 0;
            // Determine the number of decimal places from the inputs
            int decimalPlaces = Math.max(getDecimalPlaces(args[0]), getDecimalPlaces(args[2]));

            // Check if operator is addition or subtraction
            if (operator.equals("+")) {
                result = num1 + num2;
            } else if (operator.equals("-")) {
                result = num1 - num2;
            } else {
                // Display an error for invalid operators
                System.out.println("Unsupported operator. Only '+' and '-' are allowed.");
                printFooter(ucid, 1);
                return;
            }

            // Generate the equation result (Important: ensure decimals display as the longest decimal passed)
            System.out.printf("The answer is: %." + decimalPlaces + "f\n", result);
        } catch (Exception e) {
            // Display an error for invalid input
            System.out.println("Invalid input. Please ensure correct format and valid numbers.");
        }

        printFooter(ucid, 1);
    }

    // Helper method to determine the number of decimal places in a string representation of a number
    private static int getDecimalPlaces(String number) {
        if (number.contains(".")) {
            return number.split("\\.")[1].length();
        }
        return 0;
    }
}
