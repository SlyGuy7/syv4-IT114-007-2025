package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.TitledBorder;

import Project.Client.Client;
import Project.Client.Interfaces.IReadyEvent;
import Project.Client.Interfaces.IPointsEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.User;

// Listens for updates to the room, ready status, and points
public class PlayerListView extends JPanel implements IRoomEvents, IReadyEvent, IPointsEvent {
    private JTextArea playerListArea;

    public PlayerListView() {
        super(new BorderLayout());
        this.setBorder(new TitledBorder("Players & Scores"));
        
        playerListArea = new JTextArea();
        playerListArea.setEditable(false);
        playerListArea.setBackground(new Color(240, 240, 255)); // Light blue tint for distinction
        JScrollPane scrollPane = new JScrollPane(playerListArea);
        this.add(scrollPane, BorderLayout.CENTER);
        
        Client.INSTANCE.registerCallback(this);
    }
    
    /**
     * Core method to build and format the list based on current client data.
     * This method implements the required sorting logic.
     */
    private void refreshList() {
        String listText = Client.INSTANCE.getKnownClients().values().stream()
            // 1. Sort by score (descending)
            .sorted(Comparator.comparing(User::getPoints).reversed()
                // 2. Sub-sort by name (ascending)
                .thenComparing(User::getClientName)) 
            .map(user -> String.format("[%s] %s (ID:%d) | Points: %d %s",
                user.isReady() ? "R" : " ", // Show 'R' if ready
                user.getDisplayName(),
                user.getClientId(),
                // Display 0 points if less than 0
                user.getPoints() < 0 ? 0 : user.getPoints(), 
                Client.INSTANCE.isMyClientId(user.getClientId()) ? "<- YOU" : ""))
            .collect(Collectors.joining("\n"));

        playerListArea.setText(listText);
    }
    
    // --- Interface Callbacks: Trigger a refresh on any relevant change ---
    
    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        // Triggered when someone joins/leaves, or when syncing a large list
        refreshList();
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        // Triggered when someone clicks the Ready button
        refreshList();
    }

    @Override
    public void onPointsUpdate(long clientId, int points) {
        // Triggered when a score changes
        refreshList();
    }
    
    // Required by IRoomEvents but unused here
    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
    }
}