package M4.Part3HW;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;

import M4.Part3.Server; // Assuming M4.Part3 is the correct package for Server
import M4.Part3.Constants; // Assuming M4.Part3 is the correct package for Constants
import M4.Part3.TextFX.Color;

/**
 * A server-side representation of a single client
 */
public class ServerThread extends Thread {
    private Socket client; // communication directly to "my" client
    private boolean isRunning = false; // control variable to stop this thread
    private ObjectOutputStream out = null; // exposed here for send()
    private Server server; // ref to our server so we can call methods on it more easily
    private long clientId;
    private Consumer<ServerThread> onInitializationComplete; // callback to inform when this object is ready

    /**
     * A wrapper method so we don't need to keep typing out the long/complex sysout line inside
     * * @param message
     */
    private void info(String message) {
        System.out.println(String.format("Thread[%s]: %s", this.getClientId(), message));
    }

    /**
     * Returns the status of this ServerThread
     * * @return
     */
    public boolean isRunning() {
        return isRunning;
    }

    /**
     * Wraps the Socket connection and takes a Server reference and a callback
     * * @param myClient
     * @param server
     * @param onInitializationComplete method to inform listener that this object is ready
     */
    public ServerThread(Socket myClient, Server server, Consumer<ServerThread> onInitializationComplete) {
        Objects.requireNonNull(myClient, "Client socket cannot be null");
        Objects.requireNonNull(server, "Server cannot be null");
        Objects.requireNonNull(onInitializationComplete, "callback cannot be null");
        info("ServerThread created");
        // get communication channels to single client
        this.client = myClient;
        this.server = server; // In the future we'll have a different way to reference the Server
        this.clientId = this.threadId(); // An id associated with the thread instance, used as a temporary identifier
        this.onInitializationComplete = onInitializationComplete;
    }

    public long getClientId() {
        // Note: We return clientId instead of threadId as we'll change this identifier in the future
        return this.clientId;
    }

    /**
     * One of the two ways to get this to exit the listen loop
     */
    public void disconnect() {
        if (!isRunning) {
            // prevent multiple triggers if this gets called consecutively
            return;
        }
        info("Thread being disconnected by server");
        isRunning = false;
        this.interrupt(); // breaks out of blocking read in the run() method
        cleanup(); // good practice to ensure data is written out immediately
    }

    /**
     * Sends the message over the socket
     * * @param message
     * @return true if no errors were encountered
     */
    public boolean sendToClient(String message) {
        if (!isRunning || out == null) {
            return false;
        }
        try {
            out.writeObject(message);
            out.flush();
            return true;
        } catch (IOException e) {
            info("Error sending message to client (most likely disconnected)");
            cleanup();
            return false;
        }
    }

    @Override
    public void run() {
        info("Thread starting");
        try (ObjectOutputStream out = new ObjectOutputStream(client.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(client.getInputStream());) {
            this.out = out;
            isRunning = true;
            onInitializationComplete.accept(this); // Notify server that initialization is complete
            String fromClient;
            while (isRunning) {
                try {
                    fromClient = (String) in.readObject(); // blocking method
                    if (fromClient == null) {
                        throw new IOException("Connection interrupted");
                    } else {
                        info(TextFX.colorize("Received from my client: " + fromClient, Color.CYAN));
                        processPayload(fromClient);
                    }
                } catch (ClassCastException | ClassNotFoundException cce) {
                    System.err.println("Error reading object as specified type: " + cce.getMessage());
                    cce.printStackTrace();
                } catch (IOException e) {
                    if (Thread.currentThread().isInterrupted()) {
                        info("Thread interrupted during read (likely from the disconnect() method)");
                        break;
                    }
                    info("IO exception while reading from client");
                    e.printStackTrace();
                    break;
                }
            } // close while loop
        } catch (Exception e) {
            info("General Exception");
            e.printStackTrace();
            info("My Client disconnected");
        } finally {
            isRunning = false;
            info("Exited thread loop. Cleaning up connection");
            cleanup();
            // Assuming this method exists in Server to remove the client from the map
            // server.removeClient(this.clientId); 
        }
    }

    private void processPayload(String incoming) {
        if (!processCommand(incoming)) {
            // if not command; send message to all clients via Server
            server.handleMessage(this, incoming);
        }
    }

    /**
     * Attempts to see if the message is a command and process its action
     * * @param message
     * @return true if it was a command, false otherwise
     */
    private boolean processCommand(String message) {
        boolean wasCommand = false; // control var to use as the return status

        if (message.startsWith(Constants.COMMAND_TRIGGER)) {
            // expected format will be csv for now to keep it simple
            String[] commandData = message.split(",");
            if (commandData.length >= 2) {

                final String command = commandData[1].trim();
                System.out.println(TextFX.colorize("Checking command: " + command, Color.YELLOW));

                switch (command) {
                    case "quit":
                    case "disconnect":
                    case "logout":
                    case "logoff":
                        server.handleDisconnect(this);
                        wasCommand = true;
                        break;
                    case "reverse":
                        String relevantText = String.join(",", Arrays.copyOfRange(commandData, 2, commandData.length));
                        server.handleReverseText(this, relevantText);
                        wasCommand = true;
                        break;
                    case "shuffle": // Implementation for /shuffle
                        if (commandData.length >= 3) {
                            // Rejoin the message parts, starting from index 2
                            String messageToShuffle = String.join(",", Arrays.copyOfRange(commandData, 2, commandData.length));
                            
                            // Call the Server method to handle the logic and broadcast
                            server.handleShuffleMessage(this, messageToShuffle);
                            wasCommand = true;
                        } else {
                            // Send usage hint back to client
                            sendToClient("Server: Usage: /shuffle <message>");
                            wasCommand = true;
                        }
                        break;
                    case "flip": // UCID: syv4 10/22/25
                        // Assuming this is a known command that exists in your Server class
                        // server.flipCoin("Client-" + getClientId());
                        // wasCommand = true;
                        break;
                    case "pm": { // UCID: syv4 10/22/25
                        // Assuming this is handled by Server as a space-separated command,
                        // not a CSV command as formatted here, so skipping modification.
                        break;
                    }
                    default:
                        break;
                }
            }
        }
        return wasCommand;
    }

    private void cleanup() {
        info("ServerThread cleanup() start");
        try {
            if (client != null) {
                client.close();
                info("Closed Server-side Socket");
            }
        } catch (IOException e) {
            info("Client already closed or error during close");
        }
        info("ServerThread cleanup() end");
    }
}