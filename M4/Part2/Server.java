package M4.Part2;

<<<<<<< HEAD
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private int port = 3000;
=======
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import M4.Part3HW.ServerThread;

public class Server {
    private int port = 3000;
    private ConcurrentHashMap<Long, ServerThread> connectedClients = new ConcurrentHashMap<>();
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605

    private void start(int port) {
        this.port = port;
        System.out.println("Listening on port " + this.port);
<<<<<<< HEAD
        // server listening
        try (ServerSocket serverSocket = new ServerSocket(port);
                // client wait
                Socket client = serverSocket.accept(); // blocking;
                // send to client
                PrintWriter out = new PrintWriter(client.getOutputStream(), true);
                // read from client
                BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));) {

            System.out.println("Client connected, waiting for message");
            String fromClient = "";
            while ((fromClient = in.readLine()) != null) {
                System.out.println("From client: " + fromClient);
                if ("/kill server".equalsIgnoreCase(fromClient)) {
                    // normally you wouldn't have a remote kill command, this is just for example
                    // sake
                    System.out.println("Client killed server");
                    break;
                } else if (fromClient.startsWith("/reverse")) {
                    // another example of server-side command
                    // Note: In the future command format processing will be client-side
                    // then client will send just the necessary data to the server so the server
                    // doesn't need to do as much string processing
                    StringBuilder sb = new StringBuilder(fromClient.replace("/reverse ", ""));
                    sb.reverse();
                    String rev = sb.toString();
                    System.out.println("To client: " + rev);
                    out.println(rev);
                } else {
                    System.out.println("To client: " + fromClient);
                    out.println(fromClient);
                }
            }
        } catch (IOException e) {
            System.out.println("Exception from start()");
            e.printStackTrace();
        } finally {
            System.out.println("closing server socket");
=======
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                System.out.println("Waiting for next client");
                Socket client = serverSocket.accept();
                System.out.println("Client connected");
                ServerThread serverThread = new ServerThread(client, this, this::onServerThreadInitialized);
                serverThread.start();
            }
        } catch (IOException e) {
            System.err.println("Error accepting connection");
            e.printStackTrace();
        } finally {
            System.out.println("Closing server socket");
        }
    }

    private void onServerThreadInitialized(ServerThread serverThread) {
        connectedClients.put(serverThread.getClientId(), serverThread);
        long newId = serverThread.getClientId();
        System.out.println("New client connected: User[" + newId + "]");
        broadcast("User[" + newId + "] has joined the chat.");
    }

    private void broadcast(String message) {
        for (ServerThread client : connectedClients.values()) {
            client.sendToClient("Server Broadcast: " + message);
        }
    }

    public void removeClient(long clientId) {
        connectedClients.remove(clientId);
        System.out.println("Client disconnected and removed: User[" + clientId + "]");
        broadcast("User[" + clientId + "] has left the chat.");
    }

    public void handleDisconnect(ServerThread clientThread) {
        clientThread.disconnect();
    }

    public void handleReverseText(ServerThread clientThread, String textToReverse) {
        StringBuilder sb = new StringBuilder(textToReverse);
        sb.reverse();
        String rev = sb.toString();
        System.out.println("To client: " + rev);
        clientThread.sendToClient("Reversed: " + rev);
    }

    public void flipCoin(String senderName) {
        String result = (new Random().nextBoolean()) ? "Heads" : "Tails";
        broadcast(senderName + " flipped a coin and got: " + result);
    }

    public void handlePrivateMessage(ServerThread sender, long targetId, String message) {
        ServerThread target = getClientById(targetId);
        String who = "User[" + sender.getClientId() + "]";
        if (target == null) {
            sender.sendToClient("Server: User[" + targetId + "] not found");
            return;
        }
        String line = "PM from " + who + ": " + message;
        sender.sendToClient("Server: Sent: " + line);
        target.sendToClient("Server: " + line);
    }

    private ServerThread getClientById(long targetId) {
        return connectedClients.get(targetId);
    }

    public void handleMessage(ServerThread clientThread, String fromClient) {
        if (fromClient.startsWith("/pm")) {
            String[] parts = fromClient.split("\\s+", 3);
            if (parts.length >= 3) {
                try {
                    long targetId = Long.parseLong(parts[1]);
                    String message = parts[2];
                    handlePrivateMessage(clientThread, targetId, message);
                } catch (NumberFormatException e) {
                    clientThread.sendToClient("Error: Target ID must be a number.");
                }
            } else {
                clientThread.sendToClient("Usage: /pm <targetId> <message>");
            }
        } else {
            broadcast("User[" + clientThread.getClientId() + "]: " + fromClient);
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
        }
    }

    public static void main(String[] args) {
        System.out.println("Server Starting");
        Server server = new Server();
        int port = 3000;
        try {
            port = Integer.parseInt(args[0]);
        } catch (Exception e) {
<<<<<<< HEAD
            // can ignore, will either be index out of bounds or type mismatch
            // will default to the defined value prior to the try/catch
=======
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
        }
        server.start(port);
        System.out.println("Server Stopped");
    }
}