package Project.Common;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * A choice in Rock-Paper-Scissors. LIZARD and SPOCK are the optional RPS-5
 * ("Rock-Paper-Scissors-Lizard-Spock") extension.
 */
public enum Move {
    ROCK("Rock", "✊"),
    PAPER("Paper", "✋"),
    SCISSORS("Scissors", "✌"),
    LIZARD("Lizard", "🦎"),
    SPOCK("Spock", "🖖");

    private final String label;
    private final String symbol;

    Move(String label, String symbol) {
        this.label = label;
        this.symbol = symbol;
    }

    public String label() {
        return label;
    }

    /** Emoji for the move (may not render in every font). */
    public String symbol() {
        return symbol;
    }

    /** True for the two RPS-5 moves. */
    public boolean isExtended() {
        return this == LIZARD || this == SPOCK;
    }

    /** The two moves this one defeats. */
    public Set<Move> defeats() {
        return switch (this) {
            case ROCK -> EnumSet.of(SCISSORS, LIZARD);
            case PAPER -> EnumSet.of(ROCK, SPOCK);
            case SCISSORS -> EnumSet.of(PAPER, LIZARD);
            case LIZARD -> EnumSet.of(SPOCK, PAPER);
            case SPOCK -> EnumSet.of(SCISSORS, ROCK);
        };
    }

    public boolean beats(Move other) {
        return other != null && defeats().contains(other);
    }

    /** How this move defeats {@code loser}, e.g. "crushes" for Rock vs Scissors. */
    public String verbAgainst(Move loser) {
        return switch (this) {
            case ROCK -> "crushes";
            case PAPER -> loser == SPOCK ? "disproves" : "covers";
            case SCISSORS -> loser == LIZARD ? "decapitates" : "cuts";
            case LIZARD -> loser == SPOCK ? "poisons" : "eats";
            case SPOCK -> loser == SCISSORS ? "smashes" : "vaporizes";
        };
    }

    /** "Rock crushes Scissors" style description of a win. */
    public String describeWin(Move loser) {
        return String.format("%s %s %s", label, verbAgainst(loser), loser.label);
    }

    /**
     * Parses a move from player input: full names in any case, or the short forms
     * r, p, s, l and sp / k (Spock).
     */
    public static Optional<Move> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        return Optional.ofNullable(switch (value) {
            case "R", "ROCK" -> ROCK;
            case "P", "PAPER" -> PAPER;
            case "S", "SCISSORS" -> SCISSORS;
            case "L", "LIZARD" -> LIZARD;
            case "SP", "K", "SPOCK" -> SPOCK;
            default -> null;
        });
    }
}
