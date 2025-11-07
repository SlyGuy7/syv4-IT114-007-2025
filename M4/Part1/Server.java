package M4.Part1;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private int port = 3000;
<<<<<<< HEAD

=======
// UCID: syv4 10/22/25
    private void flipCoin(String who) {
        String result = (Math.random() < 0.5) ? "heads" : "tails";
        System.out.println("Server: " + who + " flipped a coin and got " + result);
}
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
    private void start(int port) {
        this.port = port;
        System.out.println("Listening on port " + this.port);
        // server listening
        try (ServerSocket serverSocket = new ServerSocket(port);
                // client wait
                Socket client = serverSocket.accept(); // blocking;
<<<<<<< HEAD

                // read from client
                BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));) {

=======
                // read from client
                BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));) {
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
            System.out.println("Client connected, waiting for message");
            String fromClient = "";
            while ((fromClient = in.readLine()) != null) {
                if ("/kill server".equalsIgnoreCase(fromClient)) {
                    // normally you wouldn't have a remote kill command, this is just for example
                    // sake
                    System.out.println("Client killed server");
                    break;
<<<<<<< HEAD
=======
                } else if ("/flip".equalsIgnoreCase(fromClient)) {
                // identify "who" as the remote socket address
                    String who = client.getRemoteSocketAddress().toString();
                    flipCoin(who);
>>>>>>> e84a3054c10beea77b2c26f905dd342c0a823605
                } else {
                    System.out.println("From client: " + fromClient);
                }
            }
        } catch (IOException e) {
            System.out.println("Exception from start()");
            e.printStackTrace();
        } finally {
            System.out.println("closing server socket");
        }
    }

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
}