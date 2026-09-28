package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.io.IOException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IConnectionEvents;
import Project.Client.Interfaces.IMessageEvents;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.LoggerUtil;

/**
 * Room chat. Messages are appended as plain styled text, never HTML, so nothing a player types
 * can inject markup (or load remote images) into other players' windows.
 */
public class ChatView extends JPanel implements IMessageEvents, IConnectionEvents, IRoomEvents {
    private final JTextPane log = new JTextPane();

    public ChatView() {
        super(new BorderLayout());
        Card card = new Card(new BorderLayout(0, 10), 14);

        card.add(Theme.sectionLabel("Chat"), BorderLayout.NORTH);

        log.setEditable(false);
        log.setOpaque(false);
        log.setBorder(BorderFactory.createEmptyBorder());
        JScrollPane scroll = new JScrollPane(log);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);

        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        JTextField text = new JTextField();
        Theme.placeholder(text, "Say something...");
        text.putClientProperty("FlatLaf.style", "margin: 6,8,6,8");
        JButton send = new JButton("Send");
        text.addActionListener(_ -> send.doClick());
        send.addActionListener(_ -> {
            String message = text.getText().trim();
            if (message.isEmpty()) {
                return;
            }
            try {
                Client.INSTANCE.sendMessage(message);
                text.setText("");
            } catch (NullPointerException | IOException e) {
                LoggerUtil.INSTANCE.severe("Error sending message", e);
            }
        });
        input.add(text, BorderLayout.CENTER);
        input.add(send, BorderLayout.EAST);
        card.add(input, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
        Client.INSTANCE.registerCallback(this);
    }

    private void append(String who, Color whoColor, String message, boolean system) {
        Theme.onUi(() -> {
            StyledDocument doc = log.getStyledDocument();
            try {
                if (doc.getLength() > 0) {
                    doc.insertString(doc.getLength(), "\n", null);
                }
                if (who != null) {
                    SimpleAttributeSet name = new SimpleAttributeSet();
                    StyleConstants.setBold(name, true);
                    StyleConstants.setForeground(name, whoColor);
                    doc.insertString(doc.getLength(), who + "  ", name);
                }
                SimpleAttributeSet body = new SimpleAttributeSet();
                if (system) {
                    StyleConstants.setForeground(body, Theme.muted());
                    StyleConstants.setItalic(body, true);
                }
                doc.insertString(doc.getLength(), message, body);
                log.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                LoggerUtil.INSTANCE.warning("Couldn't append chat message: " + e.getMessage());
            }
        });
    }

    @Override
    public void onMessageReceive(long clientId, String message) {
        if (clientId < Constants.DEFAULT_CLIENT_ID) {
            return; // game events go to the game log
        }
        if (clientId == Constants.DEFAULT_CLIENT_ID) {
            append(null, null, message, true);
            return;
        }
        String name = Client.INSTANCE.getDisplayNameFromId(clientId);
        Color color = Client.INSTANCE.isMyClientId(clientId) ? Theme.ACCENT : PlayerListView.colorFor(clientId);
        append(name, color, message, false);
    }

    @Override
    public void onClientDisconnect(long clientId) {
        boolean isMe = Client.INSTANCE.isMyClientId(clientId);
        append(null, null, (isMe ? "You" : Client.INSTANCE.getDisplayNameFromId(clientId)) + " disconnected", true);
    }

    @Override
    public void onReceiveClientId(long id) {
        append(null, null, "Connected. Say hi!", true);
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (Client.INSTANCE.isMyClientId(clientId) && isJoin && !isQuiet) {
            // New room, fresh conversation (the server then announces "You joined ...").
            Theme.onUi(() -> log.setText(""));
        }
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        // unused
    }
}
