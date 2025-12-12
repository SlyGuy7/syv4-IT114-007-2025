package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import Project.Client.Client;
import Project.Client.Interfaces.IConnectionEvents;
import Project.Client.Interfaces.IPointsEvent;
import Project.Client.Interfaces.IReadyEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Client.Interfaces.ITurnEvent;
import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.User; 

/**
 * UserListView represents a UI component that displays a list of users.
 */
public class UserListView extends JPanel
        implements IConnectionEvents, IRoomEvents, IReadyEvent, IPointsEvent, ITurnEvent {
    private final JPanel userListArea;
    private final GridBagConstraints lastConstraints; // Keep track of the last constraints for the glue
    private final HashMap<Long, UserListItem> userItemsMap; // Maintain a map of client IDs to UserListItems
    private final JLabel scoreLabel;

    public UserListView() {
        super(new BorderLayout(10, 10));
        userItemsMap = new HashMap<>();

        JPanel content = new JPanel(new GridBagLayout());
        userListArea = content;

        JScrollPane scroll = new JScrollPane(userListArea);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        this.add(scroll, BorderLayout.CENTER);

        // Add vertical glue to push items to the top
        lastConstraints = new GridBagConstraints();
        lastConstraints.gridx = 0;
        lastConstraints.gridy = GridBagConstraints.RELATIVE;
        lastConstraints.weighty = 1.0;
        lastConstraints.fill = GridBagConstraints.VERTICAL;
        this.scoreLabel = new JLabel();
        userListArea.add(Box.createVerticalGlue(), lastConstraints);
        Client.INSTANCE.registerCallback(this);
    }

    /**
     * Adds a user to the list.
     * NOTE: This method is simplified as sorting will handle the final drawing.
     */
    private void addUserListItem(long clientId, String clientName) {
        SwingUtilities.invokeLater(() -> {
            if (userItemsMap.containsKey(clientId)) {
                LoggerUtil.INSTANCE.warning("User already in the list: " + clientName);
                return;
            }
            LoggerUtil.INSTANCE.info("Adding user to list: " + clientName);
            UserListItem userItem = new UserListItem(clientId, clientName);
            userItemsMap.put(clientId, userItem);
            
        });
    }

    /**
     * Removes a user from the list.
     */
    private void removeUserListItem(long clientId) {
        SwingUtilities.invokeLater(() -> {
            LoggerUtil.INSTANCE.info("Removing user list item for id " + clientId);
            try {
                // Simply remove from the map; the sorting method will handle the redraw.
                userItemsMap.remove(clientId);
            } catch (Exception e) {
                LoggerUtil.INSTANCE.severe("Error removing user list item", e);
            }
        });
    }

    /**
     * Clears the user list.
     */
    private void clearUserList() {
        SwingUtilities.invokeLater(() -> {
            LoggerUtil.INSTANCE.info("Clearing user list");
            try {
                userItemsMap.clear();
                userListArea.removeAll();
                userListArea.revalidate();
                userListArea.repaint();
            } catch (Exception e) {
                LoggerUtil.INSTANCE.severe("Error clearing user list", e);
            }
        });
    }
    
    /**
     * Sorts the current user list items by score (descending) and then by name (ascending), 
     * and redraws the entire list.
     */
    // syv4 12/11/25
    private void sortAndRedrawUserList() {
        // 1. Convert the map values to a list for sorting
        List<UserListItem> sortedList = new ArrayList<>(userItemsMap.values());

        // 2. Define the sorting logic (Score DESC, then Name ASC)
        sortedList.sort((u1, u2) -> {
            // Get the underlying User object via the new method in Client.java
            User user1 = Client.INSTANCE.getUserById(u1.getClientId());
            User user2 = Client.INSTANCE.getUserById(u2.getClientId());

            // Handle case where client data might be momentarily missing
            if (user1 == null || user2 == null) return 0;

            // Primary sort: Points (Descending)
            int pointComparison = Integer.compare(user2.getPoints(), user1.getPoints());
            if (pointComparison != 0) {
                return pointComparison;
            }

            // Secondary sort: Name (Ascending)
            return user1.getClientName().compareTo(user2.getClientName());
        });
        
        // 3. Rebuild the UI on the Event Dispatch Thread
        // syv4 12/11/25
        SwingUtilities.invokeLater(() -> {
            userListArea.removeAll(); // Clear the current display

            // Re-add the users in sorted order
            for (UserListItem item : sortedList) {
                GridBagConstraints gbc = new GridBagConstraints();
                gbc.gridx = 0;
                gbc.gridy = userListArea.getComponentCount();
                gbc.weightx = 1;
                gbc.anchor = GridBagConstraints.NORTH;
                gbc.fill = GridBagConstraints.BOTH;
                gbc.insets = new Insets(0, 0, 5, 5);
                
                userListArea.add(item, gbc);
            }
            
            // Re-add the vertical glue component
            userListArea.add(Box.createVerticalGlue(), lastConstraints);
            
            userListArea.revalidate();
            userListArea.repaint();
        });
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (clientId == Constants.DEFAULT_CLIENT_ID) {
            clearUserList();
            return;
        }
        String displayName = Client.INSTANCE.getDisplayNameFromId(clientId);
        if (isJoin) {
            addUserListItem(clientId, displayName);
        } else {
            removeUserListItem(clientId);
        }

        sortAndRedrawUserList();
    }
    // syv4 12/11/25
    @Override
    public void onPointsUpdate(long clientId, int points) {
        if (clientId == Constants.DEFAULT_CLIENT_ID) {
            SwingUtilities.invokeLater(() -> {
                try {
                    // Reset all points on the UI side
                    userItemsMap.values().forEach(u -> u.setPoints(-1));
                    sortAndRedrawUserList(); 
                } catch (Exception e) {
                    LoggerUtil.INSTANCE.severe("Error resetting user items", e);
                }
            });
        } else if (userItemsMap.containsKey(clientId)) {
        SwingUtilities.invokeLater(() -> {
            try {
                userItemsMap.get(clientId).setPoints(points);
                
                sortAndRedrawUserList(); 
            } catch (Exception e) {
                LoggerUtil.INSTANCE.severe("Error setting user item", e);
            }
        });
    }
}
    
    @Override
    public void onClientDisconnect(long clientId) {
        removeUserListItem(clientId);
        sortAndRedrawUserList(); // Also sort on disconnect
    }
    
    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        // unused
    }

    @Override
    public void onReceiveClientId(long id) {
        // unused
    }

    @Override
    public void onTookTurn(long clientId, boolean didtakeCurn) {
        if (clientId == Constants.DEFAULT_CLIENT_ID) {
            SwingUtilities.invokeLater(() -> {
                userItemsMap.values().forEach(u -> u.setTurn(false));// reset all
            });
        } else if (userItemsMap.containsKey(clientId)) {
            SwingUtilities.invokeLater(() -> {
                userItemsMap.get(clientId).setTurn(didtakeCurn);
            });
        }
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        if (clientId == Constants.DEFAULT_CLIENT_ID) {
            SwingUtilities.invokeLater(() -> {
                try {
                    userItemsMap.values().forEach(u -> u.setTurn(false));// reset all
                } catch (Exception e) {
                    LoggerUtil.INSTANCE.severe("Error resetting user items", e);
                }
            });
        } else if (userItemsMap.containsKey(clientId)) {
            SwingUtilities.invokeLater(() -> {
                try {
                    LoggerUtil.INSTANCE.info("Setting user item ready for id " + clientId + " to " + isReady);
                    // Note: This calls setTurn, but if you want to highlight the ready state 
                    // vs the took-turn state, you should update UserListItem
                    userItemsMap.get(clientId).setTurn(isReady, Color.GRAY); 
                } catch (Exception e) {
                    LoggerUtil.INSTANCE.severe("Error setting user item", e);
                }
            });
        }
    }
}