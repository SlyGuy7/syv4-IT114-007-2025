package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import Project.Client.CardViewName;
import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.ICardControls;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.Phase;

/**
 * The connected screen: players and scores on the left, the lobby or the game in the middle,
 * and chat on the right.
 */
public class ChatGameView extends JPanel implements IRoomEvents, IPhaseEvent {
    private static final String LOBBY = "LOBBY";
    private static final String GAME = "GAME";

    private final CardLayout centerLayout = new CardLayout();
    private final JPanel center = new JPanel(centerLayout);
    private final LobbyView lobbyView = new LobbyView();

    public ChatGameView(ICardControls controls) {
        super(new BorderLayout());
        setName(CardViewName.CHAT_GAME_SCREEN.name());
        controls.registerView(CardViewName.CHAT_GAME_SCREEN.name(), this);

        PlayerListView players = new PlayerListView();
        Theme.fixedWidth(players, 270);
        players.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 0));
        add(players, BorderLayout.WEST);

        center.add(lobbyView, LOBBY);
        center.add(new GameView(), GAME);
        add(center, BorderLayout.CENTER);

        ChatView chat = new ChatView();
        Theme.fixedWidth(chat, 330);
        chat.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 16));
        add(chat, BorderLayout.EAST);

        Client.INSTANCE.registerCallback(this);
    }

    /** Shows the lobby (room browser) in the middle. */
    public void showChatOnlyView() {
        Theme.onUi(() -> {
            centerLayout.show(center, LOBBY);
            lobbyView.refresh();
        });
    }

    /** Shows the game area in the middle. */
    public void showGameView() {
        Theme.onUi(() -> centerLayout.show(center, GAME));
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (Client.INSTANCE.isMyClientId(clientId) && isJoin) {
            if (roomName == null || Constants.LOBBY.equalsIgnoreCase(roomName)) {
                showChatOnlyView();
            } else {
                showGameView();
            }
        }
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        // handled by LobbyView
    }

    @Override
    public void onReceivePhase(Phase phase) {
        showGameView();
    }
}
