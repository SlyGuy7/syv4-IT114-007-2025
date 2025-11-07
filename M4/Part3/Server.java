package M4.Part3;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
<<<<<<< HEAD
=======
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private int port = 3000;
    // connected clients
    // Use ConcurrentHashMap for thread-safe client management
    // the Long will be a unique client identifier, and ServerThread is the instance
    private final ConcurrentHashMap<Long, ServerThread> connectedClients = new ConcurrentHashMap<>();
    private boolean isRunning = true;

    private void start(int port) {
        this.port = port;
        // server listening
        System.out.println("Listening on port " + this.port);
        // Simplified client connection loop
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (isRunning) {
                System.out.println("Waiting for next client");
                Socket incomingClient = serverSocket.accept(); // blocking action, waits for a client connection
                System.out.println("Client connected");
                // wrap socket in a ServerThread, pass a callback to notify the Server when
                // they're initialized
                ServerThread serverThread = new ServerThread(incomingClient, this, this::onServerThreadInitialized);
                // start the thread (typically an external entity manages the lifecycle and we
                // don't have the thread start itself)
                serverThread.start();
                // Note: We don't yet add the ServerThread reference to our connectedClients map
            }
        } catch (IOException e) {
            System.err.println("Error accepting connection");
            e.printStackTrace();
        } finally {
            System.out.println("Closing server socket");
        }
    }

    /**
     * Callback passed to ServerThread to inform Server they're ready to receive
     * data
<<<<<<< HEAD
     * 
     * @param serverThread
=======
     * * @param serverThread
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
     */
    private void onServerThreadInitialized(ServerThread serverThread) {
        // add to connected clients list (unique id and actual reference)
        connectedClients.put(serverThread.getClientId(), serverThread);
        relay(null, String.format("*User[%s] connected*", serverThread.getClientId()));
    }

    /**
     * Takes a ServerThread and removes them from the Server
     * Adding the synchronized keyword ensures that only one thread can execute
     * these methods at a time,
     * preventing concurrent modification issues and ensuring thread safety
<<<<<<< HEAD
     * 
     * @param serverThread
=======
     * * @param serverThread
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
     */
    private synchronized void disconnect(ServerThread serverThread) {
        serverThread.disconnect();
        // remove disconnecting ServerThread from map
        ServerThread disconnectingServerThread = connectedClients.remove(serverThread.getClientId());
        if (disconnectingServerThread != null) {
            // Improved logging with user ID
            relay(null, "User[" + disconnectingServerThread.getClientId() + "] disconnected");
        }
    }

    /**
     * Relays the message from the sender to all connectedClients
     * Internally calls processCommand and evaluates as necessary.
     * Note: Clients that fail to receive a message get removed from
     * connectedClients.
     * Adding the synchronized keyword ensures that only one thread can execute
     * these methods at a time,
     * preventing concurrent modification issues and ensuring thread safety
<<<<<<< HEAD
     * 
     * @param message
     * @param sender  ServerThread (client) sending the message or null if it's a
     *                server-generated message
=======
     * * @param message
     * @param sender  ServerThread (client) sending the message or null if it's a
     *                server-generated message
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
     */
    private synchronized void relay(ServerThread sender, String message) {
        // we'll temporarily use the thread id as the client identifier to
        // show in all client's chat. This isn't good practice since it's subject to
        // change as clients connect/disconnect (i.e., a reconnecting client likely
        // won't get the same id)
        // Note: any desired changes to the message must be done before this line
        String senderString = sender == null ? "Server" : String.format("User[%s]", sender.getClientId());
        // Note: formattedMessage must be final (or effectively final) since outside
        // scope can't changed inside a callback function (see removeIf() below)
        final String formattedMessage = String.format("%s: %s", senderString, message);
        // end temp identifier

        // loop over clients and send out the message; remove client if message failed
        // to be sent
        // Note: this uses a lambda expression for each item in the values() collection,
        // it's one way we can safely remove items during iteration

        connectedClients.values().removeIf(serverThread -> {
            boolean failedToSend = !serverThread.sendToClient(formattedMessage);
            if (failedToSend) {
                System.out.println(
                        String.format("Removing disconnected client[%s] from list", serverThread.getClientId()));
                disconnect(serverThread);
            }
            return failedToSend;
        });
    }

<<<<<<< HEAD
    // start handle actions
    /**
     * Expose access to the disconnect action
     * 
     * @param serverThread
     */
=======
    public synchronized void handleShuffleMessage(ServerThread sender, String message) {
        String shuffledMessage = shuffleString(message);
        String who = String.format("User[%s]", sender.getClientId());
        
        String broadcastMessage = String.format("Shuffled from %s: %s", who, shuffledMessage);
        
        relay(null, broadcastMessage);
    }
    
    private String shuffleString(String text) {
        List<Character> characters = new ArrayList<>();
        for (char c : text.toCharArray()) {
            characters.add(c);
        }
        Collections.shuffle(characters);
        
        StringBuilder sb = new StringBuilder();
        for (char c : characters) {
            sb.append(c);
        }
        return sb.toString();
    }

    // start handle actions
    /**
     * Expose access to the disconnect action
     * * @param serverThread
     * // UCID syv4 10/22/25
     */
/**
 * Handles the /pm command (private message) and sends the message only 
 * to the original sender and the target receiver.
 * @param sender   the client who sent the private message
 * @param targetId the target client ID
 * @param message  the message to be sent
 */
protected synchronized void handlePrivateMessage(ServerThread sender, long targetId, String message) {
    // 1. Get the target receiver
    ServerThread target = connectedClients.get(targetId); 
    String senderIdString = String.format("User[%s]", sender.getClientId());

    if (target == null) {
        // Send error only to the sender
        sender.sendToClient("Server: User[" + targetId + "] not found.");
        return;
    }

    // Message format: PM from <who>: <message>
    String line = String.format("PM from %s: %s", senderIdString, message);
    
    // 2. Send confirmation to the original sender
    // Note: The message must be "from the Server" (sender=null in relay), but here we send directly
    sender.sendToClient("Server: Sent: " + line); 
    
    // 3. Send the private message to the receiver/target
    target.sendToClient("Server: " + line); 
}
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
    protected synchronized void handleDisconnect(ServerThread sender) {
        disconnect(sender);
    }

    protected synchronized void handleReverseText(ServerThread sender, String text) {
        StringBuilder sb = new StringBuilder(text);
        sb.reverse();
        String rev = sb.toString();
        relay(sender, rev);
    }

    protected synchronized void handleMessage(ServerThread sender, String text) {
        relay(sender, text);
    }
    // end handle actions

    public static void main(String[] args) {
        System.out.println("Server Starting");
        Server server = new Server();
        int port = 3000;
        try {
            port = Integer.parseInt(args[0]);
        } catch (Exception e) {
            // can ignore, will either be index out of bounds or type mismatch
            // will default to the defined value prior to the try/catch
        }
        server.start(port);
        System.out.println("Server Stopped");
    }
<<<<<<< HEAD

=======
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
}