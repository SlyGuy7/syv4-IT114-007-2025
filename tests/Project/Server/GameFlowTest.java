package Project.Server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import Project.Common.ConnectionPayload;
import Project.Common.Constants;
import Project.Common.Payload;
import Project.Common.PayloadType;
import Project.Common.Phase;
import Project.Common.PointsPayload;
import Project.Common.ReadyPayload;

/**
 * Plays whole games against a real server over sockets, with scripted bot players.
 */
@Timeout(60)
class GameFlowTest {
    private static int port;

    @BeforeAll
    static void startServer() throws Exception {
        System.setProperty("rps.roundSeconds", "3");
        System.setProperty("rps.pauseSeconds", "1");
        try (ServerSocket probe = new ServerSocket(0)) {
            port = probe.getLocalPort();
        }
        Thread server = new Thread(() -> Server.INSTANCE.start(port), "test-server");
        server.setDaemon(true);
        server.start();
        long deadline = System.currentTimeMillis() + 10_000;
        while (true) {
            try (Socket s = new Socket("localhost", port)) {
                break;
            } catch (IOException notYet) {
                if (System.currentTimeMillis() > deadline) {
                    throw notYet;
                }
                Thread.sleep(100);
            }
        }
    }

    @Test
    void lastPlayerStandingWins() throws Exception {
        String room = "arena-" + UUID.randomUUID().toString().substring(0, 8);
        try (Bot alice = new Bot("alice"); Bot bob = new Bot("bob"); Bot carol = new Bot("carol")) {
            alice.send(PayloadType.ROOM_CREATE, room);
            alice.awaitGameEvent("Press Ready");
            bob.send(PayloadType.ROOM_JOIN, room);
            bob.awaitGameEvent("Press Ready");
            carol.send(PayloadType.ROOM_JOIN, room);
            carol.awaitGameEvent("Press Ready");

            // Only the host may change settings.
            bob.send(PayloadType.TOGGLE_RPS5, null);
            bob.awaitGameEvent("Only the host");

            for (Bot b : List.of(alice, bob, carol)) {
                b.send(PayloadType.READY, null);
            }
            alice.awaitPhase(Phase.IN_PROGRESS);
            alice.awaitGameEvent("Round 1:");

            // Round 1: whoever attacks Carol plays Rock against her Scissors, so Carol is out
            // no matter how the circle was shuffled; Alice and Bob tie with each other.
            bob.send(PayloadType.TURN_ACTION, "lizard");
            bob.awaitGameEvent("only available in RPS-5");
            alice.send(PayloadType.TURN_ACTION, "rock");
            alice.send(PayloadType.TURN_ACTION, "paper");
            alice.awaitGameEvent("already locked in");
            bob.send(PayloadType.TURN_ACTION, "ROCK");
            carol.send(PayloadType.TURN_ACTION, "s");

            Payload round1 = alice.await(p -> p.getPayloadType() == PayloadType.ROUND_RESULT);
            assertTrue(round1.getMessage().contains("carol#" + carol.id + " is knocked out"), round1.getMessage());
            alice.await(p -> p.getPayloadType() == PayloadType.ELIMINATED && p.getClientId() == carol.id
                    && ((ReadyPayload) p).isReady());

            // Round 2: Carol can only watch; Paper beats Rock, Alice wins.
            alice.awaitGameEvent("Round 2:");
            carol.send(PayloadType.TURN_ACTION, "rock");
            carol.awaitGameEvent("knocked out of this game");
            alice.send(PayloadType.TURN_ACTION, "paper");
            bob.send(PayloadType.TURN_ACTION, "rock");

            Payload finalResult = bob.await(p -> p.getPayloadType() == PayloadType.ROUND_RESULT
                    && p.getMessage().startsWith("GAME OVER"));
            assertTrue(finalResult.getMessage().contains("alice#" + alice.id + " wins"), finalResult.getMessage());
            bob.awaitPhase(Phase.READY);

            int alicePoints = ((PointsPayload) bob.last(p -> p instanceof PointsPayload pp
                    && pp.getClientId() == alice.id)).getPoints();
            assertTrue(alicePoints >= 1, "Alice scored for knocking out Bob");
        }
    }

    @Test
    void playersWhoRunOutTheClockForfeit() throws Exception {
        String room = "clock-" + UUID.randomUUID().toString().substring(0, 8);
        try (Bot dana = new Bot("dana"); Bot eve = new Bot("eve")) {
            dana.send(PayloadType.ROOM_CREATE, room);
            dana.awaitGameEvent("Press Ready");
            eve.send(PayloadType.ROOM_JOIN, room);
            eve.awaitGameEvent("Press Ready");

            dana.send(PayloadType.TOGGLE_RPS5, null);
            dana.awaitGameEvent("RPS-5 is ON");
            dana.send(PayloadType.READY, null);
            eve.send(PayloadType.READY, null);
            dana.awaitGameEvent("Lizard and Spock are in play");

            dana.send(PayloadType.TURN_ACTION, "spock"); // allowed: RPS-5 on and only 2 players
            // Eve never picks; the 3-second round timer expires.
            Payload result = dana.await(p -> p.getPayloadType() == PayloadType.ROUND_RESULT
                    && p.getMessage().startsWith("GAME OVER"));
            assertTrue(result.getMessage().contains("dana#" + dana.id + " wins"), result.getMessage());
            assertTrue(dana.gameEvents().stream().anyMatch(m -> m.contains("eve#" + eve.id + " didn't pick in time")));
        }
    }

    @Test
    void messagesToPlayersInTheLobbyExplainHowToPlay() throws Exception {
        try (Bot frank = new Bot("frank")) {
            frank.send(PayloadType.TURN_ACTION, "rock");
            Payload reply = frank.await(p -> p.getPayloadType() == PayloadType.MESSAGE
                    && p.getMessage() != null && p.getMessage().contains("game room"));
            assertEquals(Constants.DEFAULT_CLIENT_ID, reply.getClientId());
        }
    }

    /** A scripted player speaking the game's wire protocol. */
    private static final class Bot implements AutoCloseable {
        private final Socket socket;
        private final ObjectOutputStream out;
        private final List<Payload> received = new CopyOnWriteArrayList<>();
        final long id;

        Bot(String name) throws Exception {
            socket = new Socket("localhost", port);
            out = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            Thread reader = new Thread(() -> {
                try {
                    while (true) {
                        received.add((Payload) in.readObject());
                    }
                } catch (Exception closed) {
                    // socket closed
                }
            }, "bot-" + name);
            reader.setDaemon(true);
            reader.start();

            ConnectionPayload hello = new ConnectionPayload();
            hello.setPayloadType(PayloadType.CLIENT_CONNECT);
            hello.setClientName(name);
            write(hello);
            id = await(p -> p.getPayloadType() == PayloadType.CLIENT_ID).getClientId();
        }

        void send(PayloadType type, String message) throws IOException {
            Payload p = new Payload();
            p.setPayloadType(type);
            p.setMessage(message);
            write(p);
        }

        private synchronized void write(Payload p) throws IOException {
            out.writeObject(p);
            out.reset();
            out.flush();
        }

        Payload await(Predicate<Payload> match) throws InterruptedException {
            long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
            while (System.nanoTime() < deadline) {
                for (Payload p : received) {
                    if (match.test(p)) {
                        return p;
                    }
                }
                Thread.sleep(20);
            }
            throw new AssertionError("Timed out waiting for payload. Received so far:\n"
                    + String.join("\n", received.stream().map(String::valueOf).toList()));
        }

        Payload last(Predicate<Payload> match) {
            Payload found = null;
            for (Payload p : received) {
                if (match.test(p)) {
                    found = p;
                }
            }
            if (found == null) {
                throw new AssertionError("No matching payload received");
            }
            return found;
        }

        void awaitGameEvent(String text) throws InterruptedException {
            await(p -> p.getPayloadType() == PayloadType.MESSAGE && p.getClientId() == Constants.GAME_EVENT_CHANNEL
                    && p.getMessage() != null && p.getMessage().contains(text));
        }

        void awaitPhase(Phase phase) throws InterruptedException {
            await(p -> p.getPayloadType() == PayloadType.PHASE && phase.name().equals(p.getMessage()));
        }

        List<String> gameEvents() {
            return received.stream()
                    .filter(p -> p.getPayloadType() == PayloadType.MESSAGE && p.getClientId() == Constants.GAME_EVENT_CHANNEL)
                    .map(Payload::getMessage).toList();
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
