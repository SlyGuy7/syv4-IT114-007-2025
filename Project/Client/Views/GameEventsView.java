package Project.Client.Views;

import java.awt.BorderLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IMessageEvents;
import Project.Client.Interfaces.IReadyEvent;
import Project.Common.Constants;
import Project.Common.LoggerUtil;

/** Running log of everything the game announces (rounds, knockouts, winners). */
public class GameEventsView extends JPanel implements IMessageEvents, IReadyEvent {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final JTextPane log = new JTextPane();

    public GameEventsView() {
        super(new BorderLayout());
        Card card = new Card(new BorderLayout(0, 8), 14);
        card.add(Theme.sectionLabel("Game log"), BorderLayout.NORTH);
        log.setEditable(false);
        log.setOpaque(false);
        JScrollPane scroll = new JScrollPane(log);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
        Client.INSTANCE.registerCallback(this);
    }

    public void addText(String text) {
        boolean highlight = text.startsWith("Round ") && text.contains("results")
                || text.contains(" wins") || text.startsWith("Game on") || text.startsWith("Game over");
        Theme.onUi(() -> {
            StyledDocument doc = log.getStyledDocument();
            try {
                if (doc.getLength() > 0) {
                    doc.insertString(doc.getLength(), "\n", null);
                }
                SimpleAttributeSet time = new SimpleAttributeSet();
                StyleConstants.setForeground(time, Theme.muted());
                doc.insertString(doc.getLength(), LocalTime.now().format(TIME) + "   ", time);
                SimpleAttributeSet body = new SimpleAttributeSet();
                if (highlight) {
                    StyleConstants.setBold(body, true);
                }
                if (text.contains(" wins")) {
                    StyleConstants.setForeground(body, Theme.SUCCESS);
                }
                doc.insertString(doc.getLength(), text, body);
                log.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                LoggerUtil.INSTANCE.warning("Couldn't append game event: " + e.getMessage());
            }
        });
    }

    @Override
    public void onMessageReceive(long id, String message) {
        if (id == Constants.GAME_EVENT_CHANNEL && message != null) {
            addText(message);
        }
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        if (isQuiet || clientId == Constants.DEFAULT_CLIENT_ID) {
            return;
        }
        addText(String.format("%s is %s", Client.INSTANCE.getDisplayNameFromId(clientId),
                isReady ? "ready" : "not ready"));
    }
}
