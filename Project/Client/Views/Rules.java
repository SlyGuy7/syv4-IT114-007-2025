package Project.Client.Views;

/** The game rules, shown on the ready screen and in the Help menu. */
final class Rules {
    private Rules() {
    }

    private static final String ITEMS = """
            <li>Everyone in a game room presses <b>Ready</b>; the game starts when all 2+ players are ready.</li>
            <li>Players sit in a random circle. Each round, everyone picks a move before the timer runs out.</li>
            <li>You attack the next player clockwise. If your move beats theirs, <b>they're out</b> and you score a point.</li>
            <li>Don't pick in time and you forfeit. If a round would knock out everyone, it's a standoff and nobody leaves.</li>
            <li><b>RPS-5</b> (host setting): Lizard and Spock join the fight once 3 or fewer players remain.</li>
            """;

    private static final String MATCHUPS = "Rock crushes Scissors &amp; Lizard &middot; Paper covers Rock &amp; disproves Spock"
            + " &middot; Scissors cut Paper &amp; decapitate Lizard &middot; Lizard eats Paper &amp; poisons Spock"
            + " &middot; Spock smashes Scissors &amp; vaporizes Rock";

    /** Full rules with every matchup, for the Help dialog. */
    static final String HTML = "<html><body style='width: 380px'><p><b>Last player standing wins.</b></p>"
            + "<ul style='margin-left: 16px'>" + ITEMS + "</ul><p style='color: gray'>" + MATCHUPS + "</p></body></html>";

    /** Rules list only, wrapped to {@code width} pixels. */
    static String compact(int width) {
        return "<html><body style='width: " + width + "px'><ul style='margin-left: 14px; margin-top: 0'>" + ITEMS
                + "</ul></body></html>";
    }
}
