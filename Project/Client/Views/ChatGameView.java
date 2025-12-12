package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JSplitPane;

import Project.Client.CardViewName;
import Project.Client.Client;
import Project.Client.Interfaces.ICardControls;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.Phase;

public class ChatGameView extends JPanel implements IRoomEvents, IPhaseEvent {
    private final ChatView chatView;
    private final GameView gameView;
    private final JSplitPane splitPane;
    private final PlayerListView playerListView;
    private final JSplitPane masterSplitPane;

    public ChatGameView(ICardControls controls) {
        super();
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS)); // Keep existing layout

        // Set panel name and register for card navigation
        setName(CardViewName.CHAT_GAME_SCREEN.name());
        controls.registerView(CardViewName.CHAT_GAME_SCREEN.name(), this);

        // 1. Initialize all sub-views
        playerListView = new PlayerListView(); // <--- NEW PLAYER LIST
        chatView = new ChatView(controls);
        gameView = new GameView(controls);
        gameView.setVisible(false);
        gameView.setBackground(Color.BLUE);
        chatView.setBackground(Color.GRAY);

        // 2. Original split pane (Game Area | Chat Area)
        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, gameView, chatView);
        splitPane.setResizeWeight(0.6); // 60% for game, 40% for chat
        splitPane.setOneTouchExpandable(false);
        splitPane.setEnabled(false); // Prevent user from moving the divider

        // 3. MASTER split pane (Player List | Game/Chat Area)
        // We set the Player List (playerListView) on the left, and the combined Game/Chat split on the right
        masterSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, playerListView, splitPane); // <--- NEW MASTER SPLIT
        masterSplitPane.setResizeWeight(0.25); // Player List gets 25% of the total width
        masterSplitPane.setOneTouchExpandable(false);
        masterSplitPane.setEnabled(false); 

        // Add the new master split pane to the main view
        add(masterSplitPane, BorderLayout.CENTER); // Changed to masterSplitPane
        
        // Listener should be on the GameView (to trigger resizing when GameView is shown)
        gameView.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                 // Adjust the inner split pane divider for game visibility
                 splitPane.setDividerLocation(0.6);
            }
        });
        
        // Start with chat only and Player List visible
        showChatOnlyView();
        showChatOnlyView();
        Client.INSTANCE.registerCallback(this);
    }
    /**
     * Shows both game and chat views in a split pane.
     * Sets divider to 60% for gameView, 40% for chatView.
     */

    public void showGameView() {
        gameView.setVisible(true); // Make gameView visible
        splitPane.setDividerLocation(0.6); // Inner split: Restore split (60% game)
        
        // Master split: Player List still visible, pushing the game/chat area over
        masterSplitPane.setDividerLocation(0.20); // Maintain Player List width
        playerListView.setVisible(true);
    }

    /**
     * Hides the game view and gives all space to chatView.
     * The split pane remains, but gameView is invisible and divider is at far
     * right.
     */
    
    public void showChatOnlyView() {
        gameView.setVisible(false); // Hide gameView
        chatView.setVisible(true); // Ensure chatView is visible
        splitPane.setDividerLocation(1.0); // Inner split: all space to chatView
        
        // Master split: Set Player List to visible (e.g., 20% width)
        masterSplitPane.setDividerLocation(0.20); 
        playerListView.setVisible(true); // Player List is now always visible
        
        revalidate();
        repaint(); // Refresh the view
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        // unused
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (isJoin && Constants.LOBBY.equals(roomName)) {
            showChatOnlyView();
        }

    }

    @Override
    public void onReceivePhase(Phase phase) {
        showGameView();

    }
}
