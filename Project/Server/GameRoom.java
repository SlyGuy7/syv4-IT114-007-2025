package Project.Server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Payload;
import Project.Common.PayloadType;
import Project.Common.Phase;
import Project.Common.ReadyPayload;
import Project.Common.TimedEvent;
import Project.Common.TimerType;
import Project.Exceptions.MissingCurrentPlayerException;
import Project.Exceptions.NotPlayersTurnException;
import Project.Exceptions.PlayerNotFoundException;

public class GameRoom extends BaseGameRoom {

    // used for general rounds (usually phase-based turns)
    private TimedEvent roundTimer = null;

    // used for granular turn handling (usually turn-order turns)
    private TimedEvent turnTimer = null;
    private List<ServerThread> turnOrder = new ArrayList<>();
    private long currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
    private int round = 0;
    
    // NEW: Host and Setting Tracking
    private long hostId = Constants.DEFAULT_CLIENT_ID; 
    private boolean isRPS5Enabled = false; 

    public GameRoom(String name) {
        super(name);
    }

    /** {@inheritDoc} */
    @Override
    protected void onClientAdded(ServerThread sp) {
        // NEW: Assign Host (First player to join)
        if (hostId == Constants.DEFAULT_CLIENT_ID) {
            hostId = sp.getClientId();
        }
        
        try {
            // sync GameRoom state to new client
            syncCurrentPhase(sp);
            
            // sync only what's necessary for the specific phase
            syncReadyStatus(sp);
            if (currentPhase != Phase.READY) {
                syncTurnStatus(sp); 
                syncPlayerPoints(sp);
            }
        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("Crash in onClientAdded", e);
            e.printStackTrace(); 
        }
    }

    /** {@inheritDoc} */
    @Override
    // syv4 12/11/25
    protected void onClientRemoved(ServerThread sp) {
        LoggerUtil.INSTANCE.info("Player Removed, remaining: " + clientsInRoom.size());
        long removedClient = sp.getClientId();
        turnOrder.removeIf(player -> player.getClientId() == sp.getClientId());
        
        // NEW: Reassign Host if Host leaves
        if (removedClient == hostId && !clientsInRoom.isEmpty()) {
            hostId = clientsInRoom.keySet().iterator().next(); // Assign next available player
            sendGameEvent("Host left. New host assigned.");
        }

        if (clientsInRoom.isEmpty()) {
            hostId = Constants.DEFAULT_CLIENT_ID; // Reset host
            resetReadyTimer();
            resetTurnTimer();
            resetRoundTimer();
            onSessionEnd();
        } else if (removedClient == currentTurnClientId) {
            onTurnStart();
        }
    }

    // --- NEW: RPS-5 Toggle Logic ---
    public synchronized void handleToggleRPS5(ServerThread client) {
        // SECURITY CHECK: Verify the sender is the host
        if (client.getClientId() != hostId) {
            client.sendMessage(Constants.DEFAULT_CLIENT_ID, "Only the host can change settings.");
            return; 
        }

        if (currentPhase != Phase.READY) {
            client.sendMessage(Constants.DEFAULT_CLIENT_ID, "You can only change settings during the Ready phase.");
            return;
        }

        isRPS5Enabled = !isRPS5Enabled;
        sendGameEvent("RPS-5 Mode is now " + (isRPS5Enabled ? "ENABLED" : "DISABLED"));
    }

    // timer handlers
    private void startRoundTimer() {
        roundTimer = new TimedEvent(30, () -> onRoundEnd());
        roundTimer.setTickCallback((time) -> {
            sendCurrentTime(TimerType.ROUND, time);
        });
    }    

    private void resetRoundTimer() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
            sendCurrentTime(TimerType.ROUND, -1);
        }
    }

    private void startTurnTimer() {
        turnTimer = new TimedEvent(30, () -> onTurnEnd());
        turnTimer.setTickCallback((time) -> {
            sendCurrentTime(TimerType.TURN, time);
        });
    }
    
    private void sendCurrentTime(TimerType timerType, int time) {
        Payload timePayload = new Payload();
        timePayload.setPayloadType(PayloadType.TIME);
        timePayload.setTime(time);
        timePayload.setTimerType(timerType);
        sendMessage(null, timePayload);
    }

    private void resetTurnTimer() {
        if (turnTimer != null) {
            turnTimer.cancel();
            turnTimer = null;
            sendCurrentTime(TimerType.TURN, -1);
        }
    }

    // lifecycle methods

    @Override
    protected void onSessionStart() {
        LoggerUtil.INSTANCE.info("onSessionStart() start");
        changePhase(Phase.IN_PROGRESS);
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        setTurnOrder();
        round = 0;
        LoggerUtil.INSTANCE.info("onSessionStart() end");
        onRoundStart();
    }

    @Override
    protected void onRoundStart() {
        LoggerUtil.INSTANCE.info("onRoundStart() start");
        resetRoundTimer();
        resetTurnStatus(); 
        
        clientsInRoom.values().forEach(client -> {
            client.setCurrentChoice(null); 
        });
        
        round++;
        sendGameEvent(String.format("Round %d has started", round));
        LoggerUtil.INSTANCE.info("onRoundStart() end");
        startRoundTimer();
    }

    @Override
    protected void onTurnStart() {}

    @Override
    protected void onTurnEnd() {
        LoggerUtil.INSTANCE.info("onTurnEnd() start (Turn Timer Expired)");
        resetTurnTimer(); 
        onRoundEnd();
        LoggerUtil.INSTANCE.info("onTurnEnd() end");
    }

    protected void onRoundEnd() {
        LoggerUtil.INSTANCE.info("onRoundEnd() start");
        resetRoundTimer();

        calculateRoundResults();

        final int MAX_ROUNDS = 5; 
        if (round >= MAX_ROUNDS) { 
            sendGameEvent("Game Over! Final scores calculated.");
            onSessionEnd();
        } else {
            onRoundStart();
        }
    }
    // syv4 12/11/25
    private void calculateRoundResults() {
        List<ServerThread> players = clientsInRoom.values().stream()
                .filter(ServerThread::isReady) 
                .collect(Collectors.toList());

        if (players.size() < 2) {
            sendGameEvent("Not enough ready players to calculate results.");
            return;
        }
        if (players.size() > 2) {
            LoggerUtil.INSTANCE.warning("More than 2 players found, only calculating results for the first two.");
        }

        ServerThread p1 = players.get(0);
        ServerThread p2 = players.get(1);

        String c1 = p1.getCurrentChoice();
        String c2 = p2.getCurrentChoice();

        if (c1 == null) c1 = "NONE";
        if (c2 == null) c2 = "NONE";

        String resultMessage;
        
        if (c1.equalsIgnoreCase(c2)) {
            resultMessage = String.format("Round %d: It's a TIE! Both chose %s", round, c1);
        } else if (doesABeatB(c1, c2)) {
            resultMessage = String.format("Round %d: %s (%s) beats %s (%s)!",
                    round, p1.getDisplayName(), c1, p2.getDisplayName(), c2);
            p1.changePoints(1); // Standardized to 1 point
        } else {
            resultMessage = String.format("Round %d: %s (%s) beats %s (%s)!",
                    round, p2.getDisplayName(), c2, p1.getDisplayName(), c1);
            p2.changePoints(1);
        }

        sendGameEvent(resultMessage);
        
        // NEW: Broadcast scores to everyone (including self-update)
        clientsInRoom.values().forEach(sp -> {
            sendPlayerPoints(sp);
            sp.sendSelfPoints(sp.getPoints()); // Assuming you added sendSelfPoints to ServerThread
        });
    }

    // --- NEW: RPS-5 Battle Logic ---
    private boolean doesABeatB(String a, String b) {
        a = a.toUpperCase();
        b = b.toUpperCase();

        // Standard RPS
        if (a.equals("ROCK") && (b.equals("SCISSORS") || b.equals("LIZARD"))) return true;
        if (a.equals("PAPER") && (b.equals("ROCK") || b.equals("SPOCK"))) return true;
        if (a.equals("SCISSORS") && (b.equals("PAPER") || b.equals("LIZARD"))) return true;

        // Extra RPS-5 Options
        if (a.equals("LIZARD") && (b.equals("SPOCK") || b.equals("PAPER"))) return true;
        if (a.equals("SPOCK") && (b.equals("SCISSORS") || b.equals("ROCK"))) return true;

        return false;
    }

    @Override
    protected void onSessionEnd() {
        LoggerUtil.INSTANCE.info("onSessionEnd() start");
        turnOrder.clear();
        currentTurnClientId = Constants.DEFAULT_CLIENT_ID;
        resetReadyStatus();
        resetTurnStatus();
        changePhase(Phase.READY);
        LoggerUtil.INSTANCE.info("onSessionEnd() end");
    }

    // send/sync data methods
    private void syncPlayerPoints(ServerThread incomingClient) {
        clientsInRoom.values().forEach(serverUser -> {
            if (serverUser.getClientId() != incomingClient.getClientId()) {
                boolean failedToSync = !incomingClient.sendPlayerPoints(serverUser.getClientId(),
                        serverUser.getPoints());
                if (failedToSync) {
                     disconnect(serverUser);
                }
            }
        });
    }

    private void sendPlayerPoints(ServerThread sp) {
        clientsInRoom.values().removeIf(spInRoom -> {
            boolean failedToSend = !spInRoom.sendPlayerPoints(sp.getClientId(), sp.getPoints());
            if (failedToSend) {
                removeClient(spInRoom);
            }
            return failedToSend;
        });
    }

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
                    disconnect(serverUser);
                }
            }
        });
    }

    private void resetTurnStatus() {
        clientsInRoom.values().forEach(sp -> {
            sp.setTookTurn(false);
        });
        sendResetTurnStatus();
    }

    private void setTurnOrder() {
        turnOrder.clear();
        turnOrder = clientsInRoom.values().stream().filter(ServerThread::isReady).collect(Collectors.toList());
        Collections.shuffle(turnOrder);
    }

    private void checkAllTookTurn() {
        int numReady = clientsInRoom.values().stream()
                .filter(sp -> sp.isReady())
                .toList().size();
        int numTookTurn = clientsInRoom.values().stream()
                .filter(sp -> sp.isReady() && sp.didTakeTurn())
                .toList().size();
        if (numReady == numTookTurn) {
            sendGameEvent(
                    String.format("All players have taken their turn (%d/%d) ending the round", numTookTurn, numReady));
            onRoundEnd();
        }
    }

    // --- NEW: Validation and Turn Handling ---
    
    // Helper method to determine if a specific move is allowed right now
    private boolean isValidMove(String move) {
        if (move == null) return false;
        move = move.toUpperCase();
        boolean isStandard = move.equals("ROCK") || move.equals("PAPER") || move.equals("SCISSORS");
        boolean isExtra = move.equals("LIZARD") || move.equals("SPOCK");

        // 1. If it's a standard move, it's always allowed
        if (isStandard) return true;

        // 2. If it's an extra move, check the conditions
        if (isExtra) {
            // Feature must be enabled
            if (!isRPS5Enabled) return false; 

            // OPTION 2 LOGIC: Only activate if 3 or fewer players remain
            long activePlayerCount = clientsInRoom.values().stream().filter(ServerThread::isReady).count();
            if (activePlayerCount > 3) {
                return false; // Too many players, stick to standard RPS
            }
            
            return true; // RPS-5 enabled AND player count <= 3
        }

        return false; // Unknown command
    }

    // receive data from ServerThread
    public synchronized void handleReady(ServerThread client) {
        boolean newReadyStatus = !client.isReady(); 
        client.setReady(newReadyStatus);
        
        ReadyPayload rp = new ReadyPayload();
        rp.setPayloadType(PayloadType.SYNC_READY);
        rp.setClientId(client.getClientId());
        rp.setReady(newReadyStatus);
        
        sendMessage(client, rp); 

        LoggerUtil.INSTANCE.info(String.format("Client %s is now %s", 
        client.getDisplayName(), 
        newReadyStatus ? "READY" : "NOT READY"));
        
        checkStartGame();
    }
    
    private void checkStartGame() {
        final int MIN_PLAYERS = 3; 

        List<ServerThread> players = clientsInRoom.values().stream()
                .collect(Collectors.toList());

        long readyCount = players.stream()
                .filter(ServerThread::isReady)
                .count();
        
        if (players.size() >= MIN_PLAYERS && readyCount == players.size()) {
            if (currentPhase == Phase.READY) {
                LoggerUtil.INSTANCE.info(String.format("All %d players are ready. Starting session.", players.size()));
                onSessionStart();
            } else {
                LoggerUtil.INSTANCE.warning("Attempted to start game but not in READY phase.");
            }
        } else {
            LoggerUtil.INSTANCE.info(String.format("Waiting for players. Ready: %d/%d (Min: %d)", 
                readyCount, players.size(), MIN_PLAYERS));
        }
    }

    @Override
    // syv4 12/11/25
    protected void handleTurnAction(ServerThread currentUser, String move) {
        // Basic Checks
        try {
            checkPlayerInRoom(currentUser);
            checkCurrentPhase(currentUser, Phase.IN_PROGRESS);
            checkIsReady(currentUser);
            
            if (currentUser.didTakeTurn()) {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "You have already taken your turn this round");
                return;
            }

            // --- NEW: Validation Check ---
            if (isValidMove(move)) {
                currentUser.setCurrentChoice(move);
                currentUser.setTookTurn(true);

                sendGameEvent(String.format("%s made a choice", currentUser.getDisplayName()));
                sendTurnStatus(currentUser, true);

                checkAllTookTurn();
            } else {
                currentUser.sendMessage(Constants.DEFAULT_CLIENT_ID, "Invalid Move! LIZARD/SPOCK are only available when enabled and player count is 3 or less.");
            }

        } catch (Exception e) {
            LoggerUtil.INSTANCE.severe("handleTurnAction exception", e);
        }
    }
    // syv4 12/11/25
    private void sendGameEvent(String message) {
        clientsInRoom.values().forEach(sp -> {
            sp.sendMessage(Constants.DEFAULT_CLIENT_ID, message);
        });
    }

    @Override
    protected void checkPlayerInRoom(ServerThread client) {
        if (!clientsInRoom.containsKey(client.getClientId())) {
            throw new RuntimeException("Player not in room");
        }
    }

    @Override
    protected void checkCurrentPhase(ServerThread client, Phase requiredPhase) {
        if (currentPhase != requiredPhase) {
            client.sendMessage(Constants.DEFAULT_CLIENT_ID, "Wrong phase! Current phase is: " + currentPhase);
            throw new RuntimeException("Wrong phase");
        }
    }

    @Override
    protected void checkIsReady(ServerThread client) {
        if (!client.isReady()) {
            client.sendMessage(Constants.DEFAULT_CLIENT_ID, "You are not ready!");
            throw new RuntimeException("Player not ready");
        }
    }
}