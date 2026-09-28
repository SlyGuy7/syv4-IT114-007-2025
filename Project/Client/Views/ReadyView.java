package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IGameStateEvents;
import Project.Client.Interfaces.IReadyEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.LoggerUtil;
import Project.Common.User;

/** Between games: ready up, see who else is ready, and (host) switch RPS-5 on. */
public class ReadyView extends JPanel implements IReadyEvent, IGameStateEvents, IRoomEvents {
    private final JButton readyButton = Theme.primaryButton("I'm ready");
    private final JLabel readyCount = Theme.title("", 15f);
    private final JLabel waitingOn = Theme.mutedLabel(" ");
    private final JCheckBox rps5 = new JCheckBox("RPS-5 mode: add Lizard and Spock");
    private final JLabel rps5Hint = Theme.mutedLabel(" ");
    private final JLabel lastResult = new JLabel();
    private boolean updatingCheckbox = false;

    public ReadyView() {
        super(new BorderLayout());
        setOpaque(false);

        Card card = new Card(new BorderLayout(0, 18), 26);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        lastResult.setFont(lastResult.getFont().deriveFont(Font.BOLD, 14f));
        lastResult.setForeground(Theme.SUCCESS);
        lastResult.setVisible(false);
        JLabel title = Theme.title("Get ready", 26f);
        JLabel subtitle = Theme.mutedLabel("The game starts as soon as everyone in the room is ready (2+ players).");
        add(content, lastResult, 8);
        add(content, title, 4);
        add(content, subtitle, 18);

        JPanel readyRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        readyRow.setOpaque(false);
        readyButton.addActionListener(_ -> {
            try {
                Client.INSTANCE.sendReady();
            } catch (IOException e) {
                LoggerUtil.INSTANCE.warning("Couldn't send ready: " + e.getMessage());
            }
        });
        readyRow.add(readyButton);
        readyRow.add(Box.createHorizontalStrut(18));
        JPanel counts = new JPanel();
        counts.setOpaque(false);
        counts.setLayout(new BoxLayout(counts, BoxLayout.Y_AXIS));
        counts.add(readyCount);
        counts.add(Box.createVerticalStrut(2));
        counts.add(waitingOn);
        readyRow.add(counts);
        add(content, readyRow, 18);

        rps5.setOpaque(false);
        rps5.addActionListener(_ -> {
            if (updatingCheckbox) {
                return;
            }
            rps5.setSelected(Client.INSTANCE.isRps5Enabled()); // wait for the server to confirm
            try {
                Client.INSTANCE.sendToggleRps5();
            } catch (IOException e) {
                LoggerUtil.INSTANCE.warning("Couldn't toggle RPS-5: " + e.getMessage());
            }
        });
        rps5Hint.setBorder(BorderFactory.createEmptyBorder(0, 26, 0, 0));
        add(content, rps5, 2);
        add(content, rps5Hint, 0);
        card.add(content, BorderLayout.NORTH);

        JPanel rules = new JPanel(new BorderLayout(0, 8));
        rules.setOpaque(false);
        rules.add(new JSeparator(), BorderLayout.NORTH);
        JPanel rulesBody = new JPanel(new BorderLayout(0, 6));
        rulesBody.setOpaque(false);
        rulesBody.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        rulesBody.add(Theme.sectionLabel("How to play"), BorderLayout.NORTH);
        rulesBody.add(new JLabel(Rules.compact(440)), BorderLayout.CENTER);
        rules.add(rulesBody, BorderLayout.CENTER);
        card.add(rules, BorderLayout.CENTER);

        add(card, BorderLayout.NORTH);
        Client.INSTANCE.registerCallback(this);
        render();
    }

    private static void add(JPanel column, JComponent c, int gapBelow) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        column.add(c);
        if (gapBelow > 0) {
            column.add(Box.createVerticalStrut(gapBelow));
        }
    }

    private void render() {
        Theme.onUi(() -> {
            Collection<User> users = Client.INSTANCE.getKnownClients().values();
            long ready = users.stream().filter(User::isReady).count();
            readyCount.setText(String.format("%d of %d ready", ready, users.size()));
            List<String> notReady = users.stream().filter(u -> !u.isReady()).map(User::getClientName).toList();
            if (users.size() < 2) {
                waitingOn.setText("Waiting for another player to join...");
            } else if (notReady.isEmpty()) {
                waitingOn.setText("Starting...");
            } else {
                waitingOn.setText("Waiting on " + String.join(", ", notReady));
            }

            User me = Client.INSTANCE.getUserById(Client.INSTANCE.getMyClientId());
            boolean iAmReady = me != null && me.isReady();
            readyButton.setText(iAmReady ? "Not ready" : "I'm ready");
            readyButton.putClientProperty("FlatLaf.style",
                    iAmReady ? "font: bold +1; margin: 12,30,12,30" : Theme.PRIMARY_STYLE + "; font: bold +3; margin: 12,30,12,30");

            updatingCheckbox = true;
            rps5.setSelected(Client.INSTANCE.isRps5Enabled());
            updatingCheckbox = false;
            boolean host = Client.INSTANCE.isHost();
            rps5.setEnabled(host);
            rps5Hint.setText(host ? "Lizard and Spock unlock once 3 or fewer players remain."
                    : "Only the room's host can change this.");
            revalidate();
            repaint();
        });
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        render();
    }

    @Override
    public void onSettings(boolean rps5Enabled, long hostId) {
        render();
    }

    @Override
    public void onRoundResult(String summary) {
        if (summary != null && summary.startsWith("GAME OVER")) {
            String headline = summary.substring(summary.indexOf('\n') + 1);
            Theme.onUi(() -> {
                lastResult.setText("<html>Last game: " + escape(headline) + "</html>");
                lastResult.setVisible(true);
            });
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (Client.INSTANCE.isMyClientId(clientId) && isJoin) {
            Theme.onUi(() -> lastResult.setVisible(false));
        }
        render();
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
    }
}
