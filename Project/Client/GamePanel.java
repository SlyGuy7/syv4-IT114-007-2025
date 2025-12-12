package Project.Client;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.StyledDocument;

import Project.Common.LoggerUtil;
import Project.Common.User;

public class GamePanel extends JPanel {

    // --- Components ---
    private JTextPane gameEventArea; // The "Game Event Panel"
    private DefaultListModel<String> userListModel; // Data for the User List
    private JList<String> userList; // The visual User List
    private JButton rockBtn, paperBtn, scissorsBtn;
    private JLabel timerLabel; // For the round countdown
    private JButton lizardBtn, spockBtn; // Future expansion buttons

    public GamePanel() {
        setLayout(new BorderLayout());

        // 1. Game Event Panel
        gameEventArea = new JTextPane();
        gameEventArea.setEditable(false);
        gameEventArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(gameEventArea);
        add(scrollPane, BorderLayout.CENTER);

        // 2. User List
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setFixedCellWidth(250);
        
        // Custom Renderer to handle colors
        userList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String text = (String) value;
                
                // Visual Logic based on status tags
                if (text.contains("[Eliminated]")) {
                    c.setForeground(Color.GRAY);
                } else if (text.contains("[Picked]")) {
                    c.setForeground(new Color(0, 128, 0)); // Dark Green
                } else {
                    c.setForeground(Color.BLACK); // Default
                }
                return c;
            }
        });
        
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(new JLabel("Scoreboard", JLabel.CENTER), BorderLayout.NORTH);
        listPanel.add(new JScrollPane(userList), BorderLayout.CENTER);
        add(listPanel, BorderLayout.EAST);

        // 3. Controls & Timer
        JPanel controlPanel = new JPanel(new BorderLayout());
        
        // A. Timer Area
        timerLabel = new JLabel("Time: --", JLabel.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 20));
        controlPanel.add(timerLabel, BorderLayout.NORTH);

        // B. RPS Buttons
        // CHANGED: 3 -> 5 to fit the extra buttons
        JPanel buttonPanel = new JPanel(new GridLayout(1, 5, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        rockBtn = createGameButton("Rock", "r");
        paperBtn = createGameButton("Paper", "p");
        scissorsBtn = createGameButton("Scissors", "s");
        lizardBtn = createGameButton("Lizard", "l");
        spockBtn = createGameButton("Spock", "o"); // 'o' for Spock to avoid conflict

        buttonPanel.add(rockBtn);
        buttonPanel.add(paperBtn);
        buttonPanel.add(scissorsBtn);
        buttonPanel.add(lizardBtn);
        buttonPanel.add(spockBtn);
        
        controlPanel.add(buttonPanel, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.SOUTH);
    }

    // Helper to create buttons with logic
    private JButton createGameButton(String label, String commandChoice) {
        JButton btn = new JButton(label);
        // CHANGED: 16 -> 12 font size so "Scissors" fits
        btn.setFont(new Font("Arial", Font.BOLD, 12));
        btn.addActionListener(e -> {
            try {
                // Send the pick command (e.g., /pick s for scissors)
                Client.INSTANCE.sendMessage("/pick " + commandChoice);
                addMessage("You picked: " + label);
                
                             
            } catch (IOException ex) {
                LoggerUtil.INSTANCE.severe("Failed to send pick", ex);
            }
        });
        return btn;
    }

    // Methods for Client.java to call

    // 1. Add text to the main game window
    public void addMessage(String text) {
        StyledDocument doc = gameEventArea.getStyledDocument();
        try {
            doc.insertString(doc.getLength(), text + "\n", null);
            gameEventArea.setCaretPosition(doc.getLength()); // Auto-scroll to bottom
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    // 2. Update the user list
    public void updateUsers(List<User> users) {
        userListModel.clear();
        
        // Sorting Logic: High points first, then by name
        List<User> sortedUsers = users.stream()
            .sorted(Comparator.comparingInt(User::getPoints).reversed()
                    .thenComparing(User::getClientName))
            .collect(Collectors.toList());

        for (User u : sortedUsers) {
            String status = "";
            // Assuming -1 or specific flag determines elimination
            boolean isEliminated = u.getPoints() < 0; 
            
            if (isEliminated) {
                status = " [Eliminated]";
            } else if (u.didTakeTurn()) {
                status = " [Picked]";
            } else {
                status = " [Waiting]";
            }
            
            // Format: "Name (ID) - Pts: X [Status]"
            String display = String.format("%s (ID: %s) - Pts: %d%s", 
                    u.getClientName(), u.getClientId(), u.getPoints(), status);
            
            userListModel.addElement(display);
        }
    }
    
    // 3. Update the Timer
    public void setTimer(int seconds) {
        timerLabel.setText("Time: " + seconds);
        if (seconds <= 5) {
            timerLabel.setForeground(Color.RED);
        } else {
            timerLabel.setForeground(Color.BLACK);
        }
    }

    // 4. Enable/Disable buttons (for rounds)
    public void toggleButtons(boolean enabled) {
        rockBtn.setEnabled(enabled);
        paperBtn.setEnabled(enabled);
        scissorsBtn.setEnabled(enabled);
        lizardBtn.setEnabled(enabled);
        spockBtn.setEnabled(enabled);
    }
}