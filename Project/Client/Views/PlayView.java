package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.IOException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import Project.Client.Client;
import Project.Client.Interfaces.ITurnEvent;
import Project.Common.Phase;

// PlayView implements ITurnEvent to visually confirm when the turn is locked
public class PlayView extends JPanel implements ITurnEvent {
    
    private final JPanel optionsPanel;
    private final JLabel instructionLabel;
    private final String PLAY_TURN_COMMAND = "/turn "; // Command to send to server

    public PlayView(String name) {
        super(new BorderLayout());
        this.setName(name);
        
        // Label to provide instructions or status
        instructionLabel = new JLabel("Waiting for game phase...", SwingConstants.CENTER);
        this.add(instructionLabel, BorderLayout.NORTH);

        // Panel to hold the choice buttons (Rock, Paper, Scissors)
        optionsPanel = new JPanel(new GridBagLayout());
        
        // --- Button Setup ---
        JButton rockBtn = createChoiceButton("ROCK");
        JButton paperBtn = createChoiceButton("PAPER");
        JButton scissorsBtn = createChoiceButton("SCISSORS");

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new java.awt.Insets(10, 10, 10, 10);
        gbc.gridx = 0;
        optionsPanel.add(rockBtn, gbc);
        gbc.gridx = 1;
        optionsPanel.add(paperBtn, gbc);
        gbc.gridx = 2;
        optionsPanel.add(scissorsBtn, gbc);
        
        this.add(optionsPanel, BorderLayout.CENTER);
        
        // Start disabled/hidden
        setButtonsEnabled(false);
        
        Client.INSTANCE.registerCallback(this);
    }
    
    // Helper to create and attach listener to buttons
    private JButton createChoiceButton(String choice) {
        JButton button = new JButton(choice);
        button.setPreferredSize(new Dimension(100, 50));
        button.addActionListener(e -> sendChoice(choice));
        return button;
    }

    // Sends the choice to the server via the established turn command
    private void sendChoice(String choice) {
        try {
            Client.INSTANCE.sendMessage(PLAY_TURN_COMMAND + choice); 
            instructionLabel.setText("You chose: " + choice + " - Waiting for round end...");
            setButtonsEnabled(false);
        } catch (IOException e) {
            instructionLabel.setText("Error sending choice.");
            e.printStackTrace();
        }
    }
    
    // Helper to enable/disable buttons
    private void setButtonsEnabled(boolean enabled) {
        for (Component component : optionsPanel.getComponents()) {
            if (component instanceof JButton) {
                ((JButton) component).setEnabled(enabled);
            }
        }
    }

    // Called by GameView when the server says the phase changed
    public void changePhase(Phase phase) {
        if (phase == Phase.IN_PROGRESS) {
            instructionLabel.setText("It is your turn! Make a choice:");
            setButtonsEnabled(true);
        } else {
            instructionLabel.setText("Waiting for game phase...");
            setButtonsEnabled(false);
        }
    }
    
    // Interface method to handle when a turn is taken or reset (visual confirmation)
    @Override
    public void onTookTurn(long clientId, boolean tookTurn) {
        if (Client.INSTANCE.isMyClientId(clientId) && !tookTurn) {
            // My turn status was reset (start of a new round)
            instructionLabel.setText("Round has reset. Make your move!");
            setButtonsEnabled(true);
        }
    }
}