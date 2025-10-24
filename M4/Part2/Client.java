package M4.Part2;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import M4.Part3HW.Constants;

/**
 * Demoing bi-directional communication between client and server
 */
public class Client {

    private Socket server = null;
    private PrintWriter out = null;
    private BufferedReader in = null;
    final Pattern ipAddressPattern = Pattern
            .compile("/connect\\s+(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}:\\d{3,5})");
    final Pattern localhostPattern = Pattern.compile("/connect\\s+(localhost:\\d{3,5})");
    private boolean isRunning = false;

    public Client() {
        System.out.println("Client Created");
    }

    public boolean isConnected() {
        if (server == null) {
            return false;
        }
        return server.isConnected() && !server.isClosed() && !server.isInputShutdown() && !server.isOutputShutdown();
    }

    private boolean connect(String address, int port) {
        try {
            server = new Socket(address, port);
            out = new PrintWriter(server.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(server.getInputStream()));
            System.out.println("Client connected");
        } catch (UnknownHostException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return isConnected();
    }

    private boolean isConnection(String text) {
        Matcher ipMatcher = ipAddressPattern.matcher(text);
        Matcher localhostMatcher = localhostPattern.matcher(text);
        return ipMatcher.matches() || localhostMatcher.matches();
    }

    private boolean processClientCommand(String text) throws IOException {
        boolean wasCommand = false;
        if (isConnection(text)) {
            String[] parts = text.trim().replaceAll(" +", " ").split(" ")[1].split(":");
            connect(parts[0].trim(), Integer.parseInt(parts[1].trim()));
            wasCommand = true;
        } else if ("/quit".equalsIgnoreCase(text)) {
            close();
            wasCommand = true;
        } else if ("/disconnect".equalsIgnoreCase(text)) {
            String[] commandData = { Constants.COMMAND_TRIGGER, "disconnect" };
            sendToServer(String.join(",", commandData));
            wasCommand = true;
        } else if (text.startsWith("/reverse")) {
            text = text.replace("/reverse", "").trim();
            String[] commandData = { Constants.COMMAND_TRIGGER, "reverse", text };
            sendToServer(String.join(",", commandData));
            wasCommand = true;
        } else if (text.startsWith("/pm ")) { // UCID: syv4 10/22/25
            String[] parts = text.trim().split("\\s+", 3);
            if (parts.length < 3) {
                System.out.println("Usage: /pm <targetId> <message>");
                return true;
            }
            String targetId = parts[1];
            String msg = parts[2];
            out.println(M4.Part3HW.Constants.COMMAND_TRIGGER + ",pm," + targetId + "," + msg);
            return true;
        }
        return wasCommand;
    }

    public void start() throws IOException {
        System.out.println("Client starting");
        try (Scanner si = new Scanner(System.in)) {
            String line = "";
            isRunning = true;
            while (isRunning) {
                try {
                    System.out.println("Waiting for input");
                    line = si.nextLine();
                    if (!processClientCommand(line)) {
                        if (isConnected()) {
                            out.println(line);
                            if (out.checkError()) {
                                System.out.println("Connection to server may have been lost");
                            }
                            String fromServer = in.readLine();
                            if (fromServer != null) {
                                System.out.println("Reply from server: " + fromServer);
                            } else {
                                System.out.println("Server disconnected");
                                break;
                            }
                        } else {
                            System.out.println("Not connected to server");
                        }
                    }
                } catch (Exception e) {
                    System.out.println("Connection dropped");
                    break;
                }
            }
            System.out.println("Exited loop");
        } catch (Exception e) {
            System.out.println("Exception from start()");
            e.printStackTrace();
        } finally {
            close();
        }
    }

    private void close() {
        try {
            System.out.println("Closing output stream");
            out.close();
        } catch (NullPointerException ne) {
            System.out.println("Outputstream was never opened so this exception is ok");
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            System.out.println("Closing input stream");
            in.close();
        } catch (NullPointerException ne) {
            System.out.println("InputStream was never opened so this exception is ok");
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            System.out.println("Closing connection");
            server.close();
            System.out.println("Closed socket");
        } catch (IOException e) {
            e.printStackTrace();
        } catch (NullPointerException ne) {
            System.out.println("Server was never opened so this exception is ok");
        }
    }

    private void sendToServer(String message) throws IOException {
        if (isConnected()) {
            out.println(message);
            out.flush(); // Ensures the data is sent immediately
        } else {
            System.out.println(
                "Not connected to server (hint: type `/connect host:port` without the quotes and replace host/port with the necessary info)"
            );
        }
    }

    public static void main(String[] args) {
        Client client = new Client();
        try {
            client.start();
        } catch (IOException e) {
            System.out.println("Exception from main()");
            e.printStackTrace();
        }
    }
}
