package Project.Client.Interfaces;

/** Game-specific updates from the server: knockouts, room settings and round results. */
public interface IGameStateEvents extends IClientEvents {
    /** A player was knocked out (or reset for a new game when {@code eliminated} is false). */
    default void onEliminated(long clientId, boolean eliminated) {
    }

    /** Room settings changed: whether RPS-5 is on and who the host is. */
    default void onSettings(boolean rps5Enabled, long hostId) {
    }

    /** Summary of the round that just ended (or the final result, starting with "GAME OVER"). */
    default void onRoundResult(String summary) {
    }
}
