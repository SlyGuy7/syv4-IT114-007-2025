package Project.Server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Phase;
import Project.Common.TimedEvent;
import Project.Exceptions.NotReadyException;
import Project.Exceptions.PhaseMismatchException;
import Project.Exceptions.PlayerNotFoundException;

public class GameRoom extends BaseGameRoom {

    // used for general rounds (usually phase-based turns)
    private TimedEvent roundTimer = null;

    // used for granular turn handling (usually turn-order turns)
    private TimedEvent turnTimer = null;
    private int round = 0;

    // Stores player choices for the current round
    private java.util.concurrent.ConcurrentHashMap<Long, String> playerChoices = new java.util.concurrent.ConcurrentHashMap<>();
    // Stores player points
    private java.util.concurrent.ConcurrentHashMap<Long, Integer> playerPoints = new java.util.concurrent.ConcurrentHashMap<>();
    // Stores elimination status
    private java.util.concurrent.ConcurrentHashMap<Long, Boolean> eliminatedPlayers = new java.util.concurrent.ConcurrentHashMap<>();

    public GameRoom(String name) {
        super(name);
    }
    // syv4 11/23/25
    /** {@inheritDoc} */
    @Override
    protected void onClientAdded(ServerThread sp) {
        // sync GameRoom state to new client
        syncCurrentPhase(sp);
        syncReadyStatus(sp);
        syncTurnStatus(sp);
    }

    /** {@inheritDoc} */
    @Override
    protected void onClientRemoved(ServerThread sp) {
        // added after Summer 2024 Demo
        // Stops the timers so room can clean up
        LoggerUtil.INSTANCE.info("Player Removed, remaining: " + clientsInRoom.size());

        if (clientsInRoom.isEmpty()) {
            resetReadyTimer();
            resetTurnTimer();
            resetRoundTimer();
            onSessionEnd();
        }
    }

    // timer handlers
    private void startRoundTimer() {
        roundTimer = new TimedEvent(30, () -> onRoundEnd());
        roundTimer.setTickCallback((time) -> System.out.println("Round Time: " + time));
    }

    private void resetRoundTimer() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
        }
    }

    private void startTurnTimer() {
        turnTimer = new TimedEvent(30, () -> onTurnEnd());
        turnTimer.setTickCallback((time) -> System.out.println("Turn Time: " + time));
    }

    private void resetTurnTimer() {
        if (turnTimer != null) {
            turnTimer.cancel();
            turnTimer = null;
        }
    }
    // end timer handlers

    // lifecycle methods

    // syv4 11/23/25
    /** {@inheritDoc} */
    @Override
    protected void onSessionStart() {
        LoggerUtil.INSTANCE.info("onSessionStart() start");
        round = 0;
        changePhase(Phase.IN_PROGRESS);
        LoggerUtil.INSTANCE.info("onSessionStart() end");
        onRoundStart();
    }

    //syv4 11/23/25
/** {@inheritDoc} */
    @Override
    protected void onRoundStart() {
        LoggerUtil.INSTANCE.info("onRoundStart() start");
        resetRoundTimer();
        resetTurnStatus();
        
        playerChoices.clear();

        round++;
        relay(null, "Round " + round + " Started! Pick r, p, or s");
        startRoundTimer();
        LoggerUtil.INSTANCE.info("onRoundStart() end");
        // Note: no turn lifecycle used here
        // Users do their actions in between roundStart and roundEnd
    }

    /** {@inheritDoc} */
    @Override
    protected void onTurnStart() {
        LoggerUtil.INSTANCE.info("onTurnStart() start");
        resetTurnTimer();

        startTurnTimer();
        LoggerUtil.INSTANCE.info("onTurnStart() end");
    }

    // Note: logic between Turn Start and Turn End is typically handled via timers
    // and user interaction
    /** {@inheritDoc} */
    @Override
    protected void onTurnEnd() {
        LoggerUtil.INSTANCE.info("onTurnEnd() start");
        resetTurnTimer(); // reset timer if turn ended without the time expiring
        LoggerUtil.INSTANCE.info("onTurnEnd() end");
    }

    // Note: logic between Round Start and Round End is typically handled via timers
    // and user interaction
    //syv4 11/23/25
/** {@inheritDoc} */
    @Override
    protected void onRoundEnd() {
        LoggerUtil.INSTANCE.info("onRoundEnd() start");
        resetRoundTimer();

        // 1. Eliminate players who didn't pick
        clientsInRoom.values().stream()
            .filter(c -> c.isReady() && !eliminatedPlayers.getOrDefault(c.getClientId(), false))
            .forEach(c -> {
                if (!playerChoices.containsKey(c.getClientId())) {
                    eliminatedPlayers.put(c.getClientId(), true);
                    c.sendMessage(Constants.DEFAULT_CLIENT_ID, "You were eliminated for not picking.");
                }
            });

        // 2. Get Active Players
        List<Long> activePlayers = clientsInRoom.keySet().stream()
            .filter(id -> !eliminatedPlayers.getOrDefault(id, false) && playerChoices.containsKey(id))
            .sorted()
            .collect(Collectors.toList());

        StringBuilder summary = new StringBuilder("Round Results:\n");

        // 3. Round Robin Battles (Clockwise: A vs B, B vs C, C vs A)
        if (activePlayers.size() > 1) {
            for (int i = 0; i < activePlayers.size(); i++) {
                Long p1Id = activePlayers.get(i);
                Long p2Id = activePlayers.get((i + 1) % activePlayers.size()); // Wrap around to first player

                String c1 = playerChoices.get(p1Id);
                String c2 = playerChoices.get(p2Id);
                
                int result = compareRPS(c1, c2);
                String p1Name = clientsInRoom.get(p1Id).getClientName();
                String p2Name = clientsInRoom.get(p2Id).getClientName();

                if (result == 1) { // P1 wins
                    addPoints(p1Id, 1);
                    eliminatedPlayers.put(p2Id, true); // P2 lost defense
                    summary.append(String.format("%s (%s) beats %s (%s)\n", p1Name, c1, p2Name, c2));
                } else if (result == -1) { // P2 wins
                    addPoints(p2Id, 1);
                    eliminatedPlayers.put(p1Id, true); // P1 lost attack
                    summary.append(String.format("%s (%s) lost to %s (%s)\n", p1Name, c1, p2Name, c2));
                } else {
                    summary.append(String.format("%s (%s) tied with %s (%s)\n", p1Name, c1, p2Name, c2));
                }
            }
        }

        relay(null, summary.toString());

        // 4. Check Game Over (Last Man Standing)
        long survivors = clientsInRoom.keySet().stream()
            .filter(id -> !eliminatedPlayers.getOrDefault(id, false)).count();

        if (survivors <= 1) {
            onSessionEnd();
        } else {
            // Start next round automatically
            onRoundStart();
        }
    }

    // 1 = p1 wins, -1 = p2 wins, 0 = tie
    private int compareRPS(String p1, String p2) {
        if (p1.equals(p2)) return 0;
        if ((p1.equals("r") && p2.equals("s")) || 
            (p1.equals("p") && p2.equals("r")) || 
            (p1.equals("s") && p2.equals("p"))) return 1;
        return -1;
    }
    //syv4 11/23/25
    private void addPoints(long clientId, int points) {
        int newScore = playerPoints.getOrDefault(clientId, 0) + points;
        playerPoints.put(clientId, newScore);
        
        // Create PointsPayload and send to everyone
        Project.Common.PointsPayload pp = new Project.Common.PointsPayload();
        pp.setClientId(clientId);
        pp.setPoints(newScore);
        
        clientsInRoom.values().forEach(c -> c.sendToClient(pp));
    }   

    //syv4 11/23/25
    /** {@inheritDoc} */
    @Override
    protected void onSessionEnd() {
        LoggerUtil.INSTANCE.info("onSessionEnd() start");
        
        // [In a full implementation, the scoreboard would be relayed here]
        
        // 1. Reset Player Data (Server-side cleanup)
        resetReadyStatus();
        resetTurnStatus();
        eliminatedPlayers.clear();
        playerChoices.clear();
        playerPoints.clear(); // Resets the points
        
        // 2. Set Phase for New Ready Check
        changePhase(Phase.READY);
        LoggerUtil.INSTANCE.info("onSessionEnd() end");
    }
    // end lifecycle methods

    // send/sync data to ServerThread(s)
    private void sendResetTurnStatus() {
        clientsInRoom.values().forEach(spInRoom -> {
            boolean failedToSend = !spInRoom.sendResetTurnStatus();
            if (failedToSend) {
                removeClient(spInRoom);
            }
        });
    }

    private void sendTurnStatus(ServerThread client, boolean tookTurn) {
        clientsInRoom.values().removeIf(spInRoom -> {
            boolean failedToSend = !spInRoom.sendTurnStatus(client.getClientId(), client.didTakeTurn());
            if (failedToSend) {
                removeClient(spInRoom);
            }
            return failedToSend;
        });
    }

    private void syncTurnStatus(ServerThread incomingClient) {
        clientsInRoom.values().forEach(serverUser -> {
            if (serverUser.getClientId() != incomingClient.getClientId()) {
                boolean failedToSync = !incomingClient.sendTurnStatus(serverUser.getClientId(),
                        serverUser.didTakeTurn(), true);
                if (failedToSync) {
                    LoggerUtil.INSTANCE.warning(
                            String.format("Removing disconnected %s from list", serverUser.getDisplayName()));
                    disconnect(serverUser);
                }
            }
        });
    }

    // end send data to ServerThread(s)

    // misc methods
    private void resetTurnStatus() {
        clientsInRoom.values().forEach(sp -> {
            sp.setTookTurn(false);
        });
        sendResetTurnStatus();
    }

    private void checkAllTookTurn() {
        int numReady = clientsInRoom.values().stream()
                .filter(sp -> sp.isReady())
                .toList().size();
        int numTookTurn = clientsInRoom.values().stream()
                // ensure to verify the isReady part since it's against the original list
                .filter(sp -> sp.isReady() && sp.didTakeTurn())
                .toList().size();
        if (numReady == numTookTurn) {
            relay(null,
                    String.format("All players have taken their turn (%d/%d) ending the round", numTookTurn, numReady));
            onRoundEnd();
        }
    }

    // start check methods

    // end check methods

    // receive data from ServerThread (GameRoom specific)

    /**
     * Handles the turn action from the client.
     * 
     * @param currentUser
     * @param exampleText (arbitrary text from the client, can be used for
     *                    additional actions or information)
     */
/**
     * Handles the Rock-Paper-Scissors turn action.
     * @param currentUser The player making the move
     * @param choice The move ("r", "p", or "s")
     */
    //syv4 11/23/25
    protected void handleTurnAction(ServerThread currentUser, String choice) {
        try {
            checkPlayerInRoom(currentUser);
            checkCurrentPhase(currentUser, Phase.IN_PROGRESS);
            checkIsReady(currentUser);

            // Check if player is eliminated
            if (eliminatedPlayers.getOrDefault(currentUser.getClientId(), false)) {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "You are eliminated and cannot pick.");
                return;
            }

            if (currentUser.didTakeTurn()) {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "You have already taken your turn this round");
                return;
            }

            // Store the choice (r, p, or s)
            if (choice != null && (choice.equalsIgnoreCase("r") || choice.equalsIgnoreCase("p") || choice.equalsIgnoreCase("s"))) {
                playerChoices.put(currentUser.getClientId(), choice.toLowerCase());
                currentUser.setTookTurn(true);
                // Tell others they picked (but hide WHAT they picked by sending true/false status)
                sendTurnStatus(currentUser, true); 
                checkAllTookTurn();
            } else {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "Invalid choice. Please pick r, p, or s.");
            }

        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        }
    }
    // end receive data from ServerThread (GameRoom specific)
}