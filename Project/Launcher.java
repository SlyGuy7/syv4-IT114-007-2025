package Project;

import java.util.Arrays;

/**
 * Entry point for the packaged jar.
 * <ul>
 * <li>{@code java -jar rps-arena.jar} opens the game window</li>
 * <li>{@code java -jar rps-arena.jar server [port]} starts a server (default port 3000)</li>
 * </ul>
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("server")) {
            Project.Server.Server.main(Arrays.copyOfRange(args, 1, args.length));
        } else {
            Project.Client.ClientUI.main(args);
        }
    }
}
