package Project.Client.Views;

import java.io.IOException;
import javax.swing.JButton;
import javax.swing.JPanel;
import Project.Client.Client;
import Project.Client.Interfaces.IReadyEvent;
import Project.Common.Constants;

public class ReadyView extends JPanel implements IReadyEvent {
    
    private JButton readyButton;

    public ReadyView() {
        // Keeps your exact button setup
        readyButton = new JButton("Ready");
        readyButton.addActionListener(_ -> {
            try {
                Client.INSTANCE.sendReady();
            } catch (IOException e1) {
                e1.printStackTrace();
            }
        });
        this.add(readyButton);
        
        // Connects to the server so we know when to disable the button
        Client.INSTANCE.registerCallback(this);
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        // If the server says WE are ready, disable the button
        if (Client.INSTANCE.isMyClientId(clientId) || clientId == Constants.DEFAULT_CLIENT_ID) {
            if (isReady) {
                readyButton.setText("Waiting...");
                readyButton.setEnabled(false);
            } else {
                readyButton.setText("Ready");
                readyButton.setEnabled(true);
            }
        }
    }
}