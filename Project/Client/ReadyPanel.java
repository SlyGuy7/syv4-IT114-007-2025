package Project.Client;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.IOException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import Project.Common.LoggerUtil;

public class ReadyPanel extends JPanel {

    private JButton readyButton;
    private JLabel statusLabel;

    public ReadyPanel() {
        // Set layout to BorderLayout to center components easily
        setLayout(new BorderLayout());

        // 1. Instruction Label (Center of the screen)
        statusLabel = new JLabel("Are you ready to play?", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 24));
        add(statusLabel, BorderLayout.CENTER);

        // 2. Ready Button (Bottom of the screen)
        readyButton = new JButton("READY");
        readyButton.setFont(new Font("Arial", Font.BOLD, 18));
        add(readyButton, BorderLayout.SOUTH);

        // 3. Button Action Listener
        readyButton.addActionListener((ActionEvent e) -> {
            try {
                // Send the ready command using the Client Singleton
                Client.INSTANCE.sendReady();
                
                // Visual feedback to let the user know it worked
                readyButton.setText("Waiting for others...");
                readyButton.setEnabled(false); // Disable to prevent spamming
            } catch (IOException ex) {
                LoggerUtil.INSTANCE.severe("Failed to send ready command");
                ex.printStackTrace();
            }
        });
    }
    
    // Method to reset the button (Called when the session restarts)
    public void reset() {
        readyButton.setText("READY");
        readyButton.setEnabled(true);
        statusLabel.setText("Are you ready to play?");
    }
}