package Project.Server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Move;
import Project.Common.Payload;
import Project.Common.Phase;
import Project.Common.TimedEvent;
import Project.Common.TimerType;

/**
 * Group Rock-Paper-Scissors, "last person standing".
 *
 * <ol>
 * <li>Everyone in the room readies up (at least {@value #MIN_PLAYERS}); the game starts when all
 * are ready.</li>
 * <li>Players are seated in a random circle. Each round everyone still in picks a move before the
 * round timer runs out.</li>
 * <li>Each player attacks the next player clockwise; see {@link RoundResolver} for the rules.
 * Knockouts score a point.</li>
 * <li>The game ends when one player (or nobody) is left, or after {@value #MAX_ROUNDS} rounds, in
 * which case the survivor with the most points wins.</li>
 * </ol>
 * The host (first player in the room) can switch on RPS-5 mode during the ready phase; Lizard and
 * Spock then become playable once {@value #RPS5_MAX_PLAYERS} or fewer players remain.
 */
public class GameRoom extends BaseGameRoom {
    static final int MIN_PLAYERS = 2;
    static final int MAX_ROUNDS = 15;
    static final int RPS5_MAX_PLAYERS = 3;

    private final int roundSeconds = Integer.getInteger("rps.roundSeconds", 30);
    private final int pauseSeconds = Integer.getInteger("rps.pauseSeconds", 3);

    private TimedEvent roundTimer = null;
    private TimedEvent pauseTimer = null;
    /** Clockwise seating of everyone who started the current game. */
    private final List<Long> seats = new ArrayList<>();
    private final Set<Long> eliminated = new LinkedHashSet<>();
    private int round = 0;
    private boolean roundOpen = false;
    /** Increments every game so stale timer callbacks from a previous game are ignored. */
    private int gameNumber = 0;

    private long hostId = Constants.DEFAULT_CLIENT_ID;
    private boolean rps5Enabled = false;

    public GameRoom(String name) {
        super(name);
    }

    // ---------------------------------------------------------------- room membership

    @Override
    protected synchronized void onClientAdded(ServerThread sp) {
        if (hostId == Constants.DEFAULT_CLIENT_ID) {
            hostId = sp.getClientId();
        }
        syncCurrentPhase(sp);
        syncReadyStatus(sp);
        broadcastSettings();
        if (currentPhase == Phase.IN_PROGRESS) {
            clientsInRoom.values().forEach(other -> {
                sp.sendTurnStatus(other.getClientId(), other.didTakeTurn(), true);
                sp.sendPlayerPoints(other.getClientId(), other.getPoints());
                sp.sendEliminated(other.getClientId(), !isStillIn(other.getClientId()));
            });
            sp.sendGameEvent("A game is in progress. You can watch and chat, and play in the next one.");
        } else {
            sp.sendGameEvent(String.format(
                    "Press Ready when you're set. The game starts when everyone here is ready (%d+ players).",
                    MIN_PLAYERS));
        }
    }

    @Override
    protected synchronized void onClientRemoved(ServerThread sp) {
        long id = sp.getClientId();
        LoggerUtil.INSTANCE.info(String.format("%s left %s, %d remaining", sp.getDisplayName(), getName(),
                clientsInRoom.size()));
        if (clientsInRoom.isEmpty()) {
            hostId = Constants.DEFAULT_CLIENT_ID;
            rps5Enabled = false;
            endGame();
            return;
        }
        if (id == hostId) {
            ServerThread newHost = clientsInRoom.values().iterator().next();
            hostId = newHost.getClientId();
            sendGameEvent(String.format("%s is now the host.", newHost.getDisplayName()));
        }
        broadcastSettings();

        if (currentPhase == Phase.IN_PROGRESS && seats.contains(id)) {
            seats.remove(Long.valueOf(id));
            eliminated.remove(id);
            sendGameEvent(String.format("%s left the game.", sp.getDisplayName()));
            if (activePlayers().size() <= 1) {
                finishGame();
            } else if (roundOpen && everyoneActivePicked()) {
                onRoundEnd();
            }
        } else if (currentPhase == Phase.READY) {
            checkStartGame();
        }
    }

    // ---------------------------------------------------------------- player actions

    /** Toggles this player's ready state; the game starts once everyone is ready. */
    @Override
    public synchronized void handleReady(ServerThread client) {
        if (currentPhase != Phase.READY) {
            client.sendGameEvent("The game has already started.");
            return;
        }
        boolean ready = !client.isReady();
        client.setReady(ready);
        broadcast(sp -> sp.sendReadyStatus(client.getClientId(), ready));
        checkStartGame();
    }

    /** Host-only: switches Lizard/Spock mode on or off before a game. */
    public synchronized void handleToggleRPS5(ServerThread client) {
        if (client.getClientId() != hostId) {
            client.sendGameEvent("Only the host can change game settings.");
            return;
        }
        if (currentPhase != Phase.READY) {
            client.sendGameEvent("Settings can only be changed between games.");
            return;
        }
        rps5Enabled = !rps5Enabled;
        broadcastSettings();
        sendGameEvent(rps5Enabled
                ? String.format("RPS-5 is ON: Lizard and Spock unlock when %d or fewer players remain.",
                        RPS5_MAX_PLAYERS)
                : "RPS-5 is OFF: classic Rock, Paper, Scissors.");
    }

    @Override
    protected synchronized void handleTurnAction(ServerThread player, String input) {
        if (currentPhase != Phase.IN_PROGRESS || !roundOpen) {
            player.sendGameEvent("There's no round in progress right now.");
            return;
        }
        if (!seats.contains(player.getClientId())) {
            player.sendGameEvent("You're watching this game. Ready up to play in the next one.");
            return;
        }
        if (eliminated.contains(player.getClientId())) {
            player.sendGameEvent("You've been knocked out of this game.");
            return;
        }
        if (player.didTakeTurn()) {
            player.sendGameEvent("You've already locked in your move for this round.");
            return;
        }
        Move move = Move.parse(input).orElse(null);
        if (move == null) {
            player.sendGameEvent(String.format("\"%s\" isn't a move. Try rock, paper or scissors.", input));
            return;
        }
        if (move.isExtended() && !extendedMovesAllowed()) {
            player.sendGameEvent(rps5Enabled
                    ? String.format("Lizard and Spock unlock when %d or fewer players remain.", RPS5_MAX_PLAYERS)
                    : "Lizard and Spock are only available in RPS-5 mode.");
            return;
        }

        player.setCurrentChoice(move);
        player.setTookTurn(true);
        broadcast(sp -> sp.sendTurnStatus(player.getClientId(), true));
        sendGameEvent(String.format("%s locked in a move.", player.getDisplayName()));

        if (everyoneActivePicked()) {
            onRoundEnd();
        }
    }

    // ---------------------------------------------------------------- game lifecycle

    private void checkStartGame() {
        List<ServerThread> players = new ArrayList<>(clientsInRoom.values());
        long ready = players.stream().filter(ServerThread::isReady).count();
        if (currentPhase == Phase.READY && players.size() >= MIN_PLAYERS && ready == players.size()) {
            onSessionStart();
        }
    }

    @Override
    protected synchronized void onSessionStart() {
        gameNumber++;
        round = 0;
        eliminated.clear();
        seats.clear();
        List<ServerThread> players = clientsInRoom.values().stream().filter(ServerThread::isReady)
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(players);
        players.forEach(sp -> seats.add(sp.getClientId()));

        clientsInRoom.values().forEach(sp -> sp.setPoints(0));
        broadcast(sp -> clientsInRoom.values().stream()
                .allMatch(other -> sp.sendPlayerPoints(other.getClientId(), 0)
                        && sp.sendEliminated(other.getClientId(), false)));

        changePhase(Phase.IN_PROGRESS);
        String circle = players.stream().map(ServerThread::getDisplayName).collect(Collectors.joining(" → "));
        sendGameEvent(String.format("Game on! Seating (clockwise): %s → %s", circle,
                players.get(0).getDisplayName()));
        onRoundStart();
    }

    @Override
    protected synchronized void onRoundStart() {
        if (currentPhase != Phase.IN_PROGRESS) {
            return;
        }
        round++;
        roundOpen = true;
        clientsInRoom.values().forEach(sp -> {
            sp.setCurrentChoice(null);
            sp.setTookTurn(false);
        });
        broadcast(ServerThread::sendResetTurnStatus);

        String extras = extendedMovesAllowed() ? " Lizard and Spock are in play!" : "";
        sendGameEvent(String.format("Round %d: %d players left. Pick your move within %d seconds.%s", round,
                activePlayers().size(), roundSeconds, extras));
        startRoundTimer();
    }

    @Override
    protected void onTurnStart() {
        // Everyone picks at the same time each round, so there are no individual turns.
    }

    @Override
    protected void onTurnEnd() {
        // See onTurnStart.
    }

    @Override
    protected synchronized void onRoundEnd() {
        if (currentPhase != Phase.IN_PROGRESS || !roundOpen) {
            return; // already resolved (the timer and the last pick can race)
        }
        roundOpen = false;
        cancelRoundTimer();

        List<RoundResolver.Pick> picks = activePlayers().stream()
                .map(clientsInRoom::get)
                .filter(Objects::nonNull)
                .map(sp -> new RoundResolver.Pick(sp.getClientId(), sp.getDisplayName(), sp.getCurrentChoice()))
                .toList();
        RoundResolver.Result result = RoundResolver.resolve(picks);

        result.points().forEach((id, pts) -> {
            ServerThread scorer = clientsInRoom.get(id);
            if (scorer != null) {
                scorer.changePoints(pts);
                broadcast(sp -> sp.sendPlayerPoints(id, scorer.getPoints()));
            }
        });
        eliminated.addAll(result.eliminated());
        result.eliminated().forEach(id -> broadcast(sp -> sp.sendEliminated(id, true)));

        String summary = describeRound(picks, result);
        sendGameEvent(summary);
        broadcast(sp -> sp.sendRoundResult(summary));

        if (result.remaining().size() <= 1 || round >= MAX_ROUNDS) {
            finishGame();
        } else {
            int game = gameNumber;
            pauseTimer = new TimedEvent(pauseSeconds, () -> {
                synchronized (this) {
                    if (game == gameNumber) {
                        onRoundStart();
                    }
                }
            });
        }
    }

    /** Announces the winner and final standings, then returns the room to the ready phase. */
    private void finishGame() {
        if (currentPhase != Phase.IN_PROGRESS) {
            return;
        }
        List<ServerThread> survivors = activePlayers().stream().map(clientsInRoom::get)
                .filter(Objects::nonNull).toList();
        String headline;
        if (survivors.isEmpty()) {
            headline = "Game over: nobody is left standing, so there's no winner this time.";
        } else if (survivors.size() == 1) {
            headline = String.format("%s wins, the last player standing!", survivors.get(0).getDisplayName());
        } else {
            int best = survivors.stream().mapToInt(ServerThread::getPoints).max().orElse(0);
            List<String> leaders = survivors.stream().filter(sp -> sp.getPoints() == best)
                    .map(ServerThread::getDisplayName).toList();
            headline = leaders.size() == 1
                    ? String.format("Round limit reached. %s wins with the most points!", leaders.get(0))
                    : String.format("Round limit reached. It's a draw between %s.", String.join(" and ", leaders));
        }

        String standings = clientsInRoom.values().stream()
                .filter(sp -> seats.contains(sp.getClientId()))
                .sorted(Comparator.comparingInt(ServerThread::getPoints).reversed()
                        .thenComparing(ServerThread::getClientName, String.CASE_INSENSITIVE_ORDER))
                .map(sp -> String.format("  %s: %d %s%s", sp.getDisplayName(), sp.getPoints(),
                        sp.getPoints() == 1 ? "point" : "points",
                        eliminated.contains(sp.getClientId()) ? " (out)" : ""))
                .collect(Collectors.joining("\n"));
        sendGameEvent(headline + "\nFinal standings:\n" + standings);
        broadcast(sp -> sp.sendRoundResult("GAME OVER\n" + headline));
        endGame();
        sendGameEvent("Ready up to play again.");
    }

    @Override
    protected synchronized void onSessionEnd() {
        endGame();
    }

    /** Stops timers and returns to the ready phase. Points stay visible until the next game starts. */
    private void endGame() {
        cancelRoundTimer();
        if (pauseTimer != null) {
            pauseTimer.cancel();
            pauseTimer = null;
        }
        gameNumber++;
        roundOpen = false;
        seats.clear();
        clientsInRoom.values().forEach(sp -> {
            sp.setCurrentChoice(null);
            sp.setTookTurn(false);
            sp.setReady(false);
        });
        broadcast(ServerThread::sendResetReady);
        broadcast(ServerThread::sendResetTurnStatus);
        changePhase(Phase.READY);
    }

    // ---------------------------------------------------------------- helpers

    private void startRoundTimer() {
        cancelRoundTimer();
        int game = gameNumber;
        int thisRound = round;
        roundTimer = new TimedEvent(roundSeconds, () -> {
            synchronized (this) {
                if (game == gameNumber && thisRound == round) {
                    sendGameEvent("Time's up!");
                    onRoundEnd();
                }
            }
        });
        roundTimer.setTickCallback(time -> broadcast(sp -> sp.sendCurrentTime(TimerType.ROUND, time)));
        broadcast(sp -> sp.sendCurrentTime(TimerType.ROUND, roundSeconds));
    }

    private void cancelRoundTimer() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
            broadcast(sp -> sp.sendCurrentTime(TimerType.ROUND, -1));
        }
    }

    /** Seated players who haven't been eliminated, in clockwise order. */
    private List<Long> activePlayers() {
        return seats.stream().filter(id -> !eliminated.contains(id)).toList();
    }

    private boolean isStillIn(long clientId) {
        return seats.contains(clientId) && !eliminated.contains(clientId);
    }

    private boolean everyoneActivePicked() {
        return activePlayers().stream().map(clientsInRoom::get).filter(Objects::nonNull)
                .allMatch(ServerThread::didTakeTurn);
    }

    private boolean extendedMovesAllowed() {
        return rps5Enabled && activePlayers().size() <= RPS5_MAX_PLAYERS;
    }

    private void broadcastSettings() {
        broadcast(sp -> sp.sendSettings(rps5Enabled, hostId));
    }

    private String describeRound(List<RoundResolver.Pick> picks, RoundResolver.Result result) {
        StringBuilder sb = new StringBuilder(String.format("Round %d results:", round));
        Map<Long, String> names = picks.stream()
                .collect(Collectors.toMap(RoundResolver.Pick::playerId, RoundResolver.Pick::name));
        result.forfeited().forEach(id -> sb.append(String.format("%n  %s didn't pick in time and is out", names.get(id))));
        // With two players both attacks are the same pairing, so show just the decisive one.
        List<RoundResolver.Battle> battles = result.battles();
        if (battles.size() == 2) {
            battles = battles.stream().filter(RoundResolver.Battle::attackerWins).findFirst()
                    .map(List::of).orElse(battles.subList(0, 1));
        }
        battles.forEach(b -> sb.append("\n  ").append(b.describe()));
        if (result.standoff()) {
            sb.append("\n  Standoff! Everyone would have been knocked out, so nobody is.");
        }
        return sb.toString();
    }

    private void sendGameEvent(String message) {
        broadcast(sp -> sp.sendGameEvent(message));
    }

    /**
     * Sends to everyone in the room. Anyone the send fails for is disconnected afterwards, not
     * while iterating the room's client map.
     */
    private void broadcast(Predicate<ServerThread> send) {
        List<ServerThread> failed = new ArrayList<>();
        for (ServerThread sp : clientsInRoom.values()) {
            if (!send.test(sp)) {
                failed.add(sp);
            }
        }
        failed.forEach(this::disconnect);
    }

    @Override
    protected void sendMessage(ServerThread sender, Payload payload) {
        broadcast(sp -> sp.sendMessage(sender != null ? sender.getClientId() : Constants.DEFAULT_CLIENT_ID, payload));
    }

    /** Current clockwise seating (for tests and diagnostics). */
    synchronized List<Long> seats() {
        return List.copyOf(seats);
    }
}
