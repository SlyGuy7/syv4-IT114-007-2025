package Project.Common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoveTest {

    @ParameterizedTest(name = "{0} beats {1}")
    @CsvSource({
            "ROCK, SCISSORS", "ROCK, LIZARD",
            "PAPER, ROCK", "PAPER, SPOCK",
            "SCISSORS, PAPER", "SCISSORS, LIZARD",
            "LIZARD, SPOCK", "LIZARD, PAPER",
            "SPOCK, SCISSORS", "SPOCK, ROCK" })
    void winningPairs(Move winner, Move loser) {
        assertTrue(winner.beats(loser));
        assertFalse(loser.beats(winner), "a move can't beat the move that beats it");
    }

    @Test
    void everyMoveBeatsExactlyTwoOthersAndNotItself() {
        for (Move move : Move.values()) {
            assertEquals(2, move.defeats().size());
            assertFalse(move.beats(move));
            assertFalse(move.beats(null));
        }
    }

    @Test
    void describesWins() {
        assertEquals("Rock crushes Scissors", Move.ROCK.describeWin(Move.SCISSORS));
        assertEquals("Paper disproves Spock", Move.PAPER.describeWin(Move.SPOCK));
        assertEquals("Spock vaporizes Rock", Move.SPOCK.describeWin(Move.ROCK));
    }

    @Test
    void parsesNamesAndShortcuts() {
        assertEquals(Optional.of(Move.ROCK), Move.parse("rock"));
        assertEquals(Optional.of(Move.PAPER), Move.parse(" P "));
        assertEquals(Optional.of(Move.SCISSORS), Move.parse("Scissors"));
        assertEquals(Optional.of(Move.LIZARD), Move.parse("l"));
        assertEquals(Optional.of(Move.SPOCK), Move.parse("sp"));
        assertEquals(Optional.empty(), Move.parse("banana"));
        assertEquals(Optional.empty(), Move.parse(null));
    }

    @Test
    void onlyLizardAndSpockAreExtended() {
        assertFalse(Move.ROCK.isExtended());
        assertTrue(Move.LIZARD.isExtended());
        assertTrue(Move.SPOCK.isExtended());
    }
}
