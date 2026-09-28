package Project.Server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import Project.Common.Move;
import Project.Server.RoundResolver.Pick;
import Project.Server.RoundResolver.Result;

class RoundResolverTest {

    private static Pick p(long id, Move move) {
        return new Pick(id, "P" + id, move);
    }

    @Test
    void twoPlayersWinnerKnocksOutLoser() {
        Result r = RoundResolver.resolve(List.of(p(1, Move.ROCK), p(2, Move.SCISSORS)));
        assertEquals(List.of(2L), r.eliminated());
        assertEquals(List.of(1L), r.remaining());
        assertEquals(Map.of(1L, 1), r.points());
        assertFalse(r.standoff());
    }

    @Test
    void twoPlayersTieChangesNothing() {
        Result r = RoundResolver.resolve(List.of(p(1, Move.PAPER), p(2, Move.PAPER)));
        assertTrue(r.eliminated().isEmpty());
        assertEquals(List.of(1L, 2L), r.remaining());
        assertTrue(r.points().isEmpty());
    }

    @Test
    void battlesGoClockwiseAndEliminationIsOnDefense() {
        // 1 -> 2 -> 3 -> 1. Rock beats Scissors (2 out); Scissors vs Scissors ties; Scissors vs Rock: 1 holds.
        Result r = RoundResolver.resolve(List.of(p(1, Move.ROCK), p(2, Move.SCISSORS), p(3, Move.SCISSORS)));
        assertEquals(3, r.battles().size());
        assertEquals(1L, r.battles().get(0).attacker().playerId());
        assertEquals(2L, r.battles().get(0).defender().playerId());
        assertEquals(List.of(2L), r.eliminated());
        assertEquals(List.of(1L, 3L), r.remaining());
        assertEquals(Map.of(1L, 1), r.points());
    }

    @Test
    void aPlayerCanWinTheirAttackAndStillBeKnockedOut() {
        // 1 Rock -> 2 Scissors (2 out), 2 Scissors -> 3 Paper (3 out), 3 Paper -> 4 Rock (4 out), 4 Rock -> 1 Rock tie.
        Result r = RoundResolver.resolve(List.of(p(1, Move.ROCK), p(2, Move.SCISSORS), p(3, Move.PAPER), p(4, Move.ROCK)));
        assertEquals(List.of(2L, 3L, 4L), r.eliminated());
        assertEquals(List.of(1L), r.remaining());
        assertEquals(Map.of(1L, 1, 2L, 1, 3L, 1), r.points());
    }

    @Test
    void fullCycleIsAStandoffWithPointsButNoEliminations() {
        // Rock -> Scissors -> Paper -> Rock: every attack wins, which would leave nobody.
        Result r = RoundResolver.resolve(List.of(p(1, Move.ROCK), p(2, Move.SCISSORS), p(3, Move.PAPER)));
        assertTrue(r.standoff());
        assertTrue(r.eliminated().isEmpty());
        assertEquals(List.of(1L, 2L, 3L), r.remaining());
        assertEquals(Map.of(1L, 1, 2L, 1, 3L, 1), r.points());
    }

    @Test
    void playersWhoDontPickForfeitAndAreSkippedInTheCircle() {
        // 2 forfeits, so 1 attacks 3 directly.
        Result r = RoundResolver.resolve(List.of(p(1, Move.PAPER), p(2, null), p(3, Move.ROCK)));
        assertEquals(List.of(2L), r.forfeited());
        assertEquals(List.of(2L, 3L), r.eliminated());
        assertEquals(List.of(1L), r.remaining());
    }

    @Test
    void loneRemainingPickerWinsByForfeit() {
        Result r = RoundResolver.resolve(List.of(p(1, null), p(2, Move.ROCK), p(3, null)));
        assertTrue(r.battles().isEmpty());
        assertEquals(List.of(2L), r.remaining());
    }

    @Test
    void nobodyPickingEliminatesEveryone() {
        Result r = RoundResolver.resolve(List.of(p(1, null), p(2, null)));
        assertEquals(List.of(1L, 2L), r.eliminated());
        assertTrue(r.remaining().isEmpty());
        assertFalse(r.standoff());
    }

    @Test
    void rps5MovesFollowTheExtendedRules() {
        Result r = RoundResolver.resolve(List.of(p(1, Move.SPOCK), p(2, Move.SCISSORS)));
        assertEquals(List.of(2L), r.eliminated());
        assertEquals("P1 vs P2: Spock smashes Scissors, P2 is knocked out", r.battles().get(0).describe());
    }
}
