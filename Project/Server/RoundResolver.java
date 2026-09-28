package Project.Server;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import Project.Common.Move;

/**
 * Pure game rules for one round of group Rock-Paper-Scissors, kept free of networking so they
 * can be unit tested.
 *
 * <p>
 * Players sit in a circle (clockwise order). Every player who picked a move attacks the next
 * player clockwise who also picked: A -> B, B -> C, C -> A. <b>Elimination happens on
 * defense</b>: if the attacker's move beats the defender's, the defender is eliminated and the
 * attacker scores a point. A tie, or a defender who would have won, changes nothing in that
 * battle (the defender gets their own attack on the next player).
 * </p>
 * <ul>
 * <li>Players who don't pick before time runs out forfeit and are eliminated.</li>
 * <li>If a round would eliminate every remaining player (e.g. Rock, Scissors, Paper around a
 * circle of three) it's a <i>standoff</i>: points are still scored but nobody is eliminated.</li>
 * </ul>
 */
public final class RoundResolver {

    private RoundResolver() {
    }

    /** A seated player and their move for the round ({@code null} if they didn't pick). */
    public record Pick(long playerId, String name, Move move) {
    }

    /** One attack in the circle. */
    public record Battle(Pick attacker, Pick defender) {
        public boolean attackerWins() {
            return attacker.move().beats(defender.move());
        }

        public boolean isTie() {
            return attacker.move() == defender.move();
        }

        /** Human-readable line for the game log. */
        public String describe() {
            String a = attacker.name();
            String d = defender.name();
            Move am = attacker.move();
            Move dm = defender.move();
            if (isTie()) {
                return String.format("%s vs %s: both played %s, no effect", a, d, am.label());
            }
            if (attackerWins()) {
                return String.format("%s vs %s: %s, %s is knocked out", a, d, am.describeWin(dm), d);
            }
            return String.format("%s vs %s: %s holds with %s", a, d, d, dm.label());
        }
    }

    /**
     * Outcome of a round.
     *
     * @param battles    attacks in clockwise order
     * @param forfeited  players eliminated for not picking
     * @param eliminated every player eliminated this round (forfeits first, then knockouts)
     * @param points     points scored this round, per player id
     * @param remaining  players still in the game, in seat order
     * @param standoff   true if knockouts were cancelled because nobody would have been left
     */
    public record Result(List<Battle> battles, List<Long> forfeited, List<Long> eliminated,
            Map<Long, Integer> points, List<Long> remaining, boolean standoff) {
    }

    /**
     * Resolves one round.
     *
     * @param seats the players still in the game, in clockwise seat order
     */
    public static Result resolve(List<Pick> seats) {
        List<Pick> picked = new ArrayList<>();
        List<Long> forfeited = new ArrayList<>();
        for (Pick seat : seats) {
            if (seat.move() == null) {
                forfeited.add(seat.playerId());
            } else {
                picked.add(seat);
            }
        }

        List<Battle> battles = new ArrayList<>();
        Map<Long, Integer> points = new LinkedHashMap<>();
        Set<Long> knockedOut = new LinkedHashSet<>();
        if (picked.size() >= 2) {
            for (int i = 0; i < picked.size(); i++) {
                Battle battle = new Battle(picked.get(i), picked.get((i + 1) % picked.size()));
                battles.add(battle);
                if (battle.attackerWins()) {
                    points.merge(battle.attacker().playerId(), 1, Integer::sum);
                    knockedOut.add(battle.defender().playerId());
                }
            }
        }

        boolean standoff = !picked.isEmpty() && knockedOut.size() == picked.size();
        if (standoff) {
            knockedOut.clear();
        }

        List<Long> eliminated = new ArrayList<>(forfeited);
        eliminated.addAll(knockedOut);
        List<Long> remaining = seats.stream()
                .map(Pick::playerId)
                .filter(id -> !eliminated.contains(id))
                .toList();
        return new Result(List.copyOf(battles), List.copyOf(forfeited), List.copyOf(eliminated),
                Map.copyOf(points), remaining, standoff);
    }
}
