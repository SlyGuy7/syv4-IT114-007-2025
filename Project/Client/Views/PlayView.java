package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IGameStateEvents;
import Project.Client.Interfaces.IMessageEvents;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Client.Interfaces.ITimeEvents;
import Project.Client.Interfaces.ITurnEvent;
import Project.Common.Constants;
import Project.Common.Move;
import Project.Common.Phase;
import Project.Common.TimerType;
import Project.Common.User;

/** During a game: round number, countdown, the move buttons and the last round's result. */
public class PlayView extends JPanel implements ITurnEvent, ITimeEvents, IGameStateEvents, IPhaseEvent, IMessageEvents {
    private static final Pattern ROUND = Pattern.compile("^Round (\\d+):");

    private final JLabel roundLabel = Theme.title("Round 1", 26f);
    private final JLabel timerLabel = new JLabel("--", SwingConstants.CENTER);
    private final JLabel status = new JLabel(" ");
    private final Map<Move, MoveButton> buttons = new EnumMap<>(Move.class);
    private final JTextArea lastRound = new JTextArea();
    private Move lockedIn = null;

    public PlayView() {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        Card card = new Card(new BorderLayout(0, 18), 24);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        status.setFont(status.getFont().deriveFont(15f));
        roundLabel.setAlignmentX(LEFT_ALIGNMENT);
        status.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(roundLabel);
        titles.add(Box.createVerticalStrut(4));
        titles.add(status);
        top.add(titles, BorderLayout.CENTER);

        timerLabel.setFont(timerLabel.getFont().deriveFont(Font.BOLD, 26f));
        timerLabel.setOpaque(true);
        timerLabel.putClientProperty("FlatLaf.style", "arc: 999");
        timerLabel.setPreferredSize(new Dimension(92, 56));
        timerLabel.setToolTipText("Seconds left to pick");
        top.add(timerLabel, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        JPanel moves = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        moves.setOpaque(false);
        for (Move move : Move.values()) {
            MoveButton b = new MoveButton(move);
            b.addActionListener(_ -> choose(move));
            buttons.put(move, b);
            moves.add(b);
        }
        card.add(moves, BorderLayout.CENTER);

        JPanel result = new JPanel(new BorderLayout(0, 6));
        result.setOpaque(false);
        result.add(Theme.sectionLabel("Last round"), BorderLayout.NORTH);
        lastRound.setEditable(false);
        lastRound.setOpaque(false);
        lastRound.setLineWrap(true);
        lastRound.setWrapStyleWord(true);
        lastRound.setFont(lastRound.getFont().deriveFont(13.5f));
        lastRound.setText("Results appear here after each round.");
        lastRound.setForeground(Theme.muted());
        result.add(lastRound, BorderLayout.CENTER);
        card.add(result, BorderLayout.SOUTH);

        add(card, BorderLayout.CENTER);
        Client.INSTANCE.registerCallback(this);
        setTimer(-1);
        render();
    }

    private void choose(Move move) {
        try {
            Client.INSTANCE.sendDoTurn(move.name());
            lockedIn = move;
            render();
        } catch (IOException e) {
            status.setText("Couldn't send your move: " + e.getMessage());
        }
    }

    private User me() {
        return Client.INSTANCE.getUserById(Client.INSTANCE.getMyClientId());
    }

    /** Players who started this game and are still in it. */
    private long playersLeft() {
        return Client.INSTANCE.getKnownClients().values().stream().filter(u -> u.isReady() && !u.isEliminated())
                .count();
    }

    private void render() {
        Theme.onUi(() -> {
            User me = me();
            boolean playing = me != null && me.isReady() && !me.isEliminated();
            boolean picked = me != null && me.didTakeTurn();
            boolean extended = Client.INSTANCE.isRps5Enabled();
            boolean extendedUnlocked = extended && playersLeft() <= 3;

            if (me != null && me.isEliminated()) {
                status.setText("You've been knocked out. Stick around to see who wins!");
                status.setForeground(Theme.DANGER);
            } else if (!playing) {
                status.setText("You're watching this game. You can play in the next one.");
                status.setForeground(Theme.muted());
            } else if (picked && lockedIn != null) {
                status.setText("Locked in: " + lockedIn.label() + ". Waiting for the others...");
                status.setForeground(Theme.SUCCESS);
            } else {
                status.setText(extendedUnlocked ? "Pick your move. Lizard and Spock are in play!" : "Pick your move!");
                status.setForeground(getForeground());
            }

            for (Map.Entry<Move, MoveButton> e : buttons.entrySet()) {
                Move move = e.getKey();
                MoveButton b = e.getValue();
                b.setVisible(!move.isExtended() || extended);
                b.setEnabled(playing && !picked && (!move.isExtended() || extendedUnlocked));
                b.setChosen(picked && move == lockedIn);
                b.setToolTipText(move.isExtended() && !extendedUnlocked
                        ? "Unlocks when 3 or fewer players remain"
                        : move.label() + " beats " + describeDefeats(move));
            }
            revalidate();
            repaint();
        });
    }

    private static String describeDefeats(Move move) {
        return String.join(" and ", move.defeats().stream().map(Move::label).toList());
    }

    private void setTimer(int seconds) {
        Theme.onUi(() -> {
            Color base = seconds >= 0 && seconds <= 5 ? Theme.DANGER : Theme.ACCENT;
            timerLabel.setText(seconds >= 0 ? String.valueOf(seconds) : "--");
            timerLabel.setForeground(base);
            timerLabel.setBackground(Theme.withAlpha(base, 36));
        });
    }

    @Override
    public void onTookTurn(long clientId, boolean didTakeTurn) {
        if (clientId == Constants.DEFAULT_CLIENT_ID && !didTakeTurn) {
            lockedIn = null; // new round
        }
        render();
    }

    @Override
    public void onTimerUpdate(TimerType timerType, int time) {
        if (timerType == TimerType.ROUND) {
            setTimer(time);
        }
    }

    @Override
    public void onEliminated(long clientId, boolean eliminated) {
        render();
    }

    @Override
    public void onSettings(boolean rps5Enabled, long hostId) {
        render();
    }

    @Override
    public void onRoundResult(String summary) {
        Theme.onUi(() -> {
            lastRound.setForeground(getForeground());
            lastRound.setText(summary.replace("GAME OVER\n", "Game over: "));
        });
    }

    @Override
    public void onReceivePhase(Phase phase) {
        if (phase == Phase.IN_PROGRESS) {
            lockedIn = null;
            Theme.onUi(() -> {
                lastRound.setText("Results appear here after each round.");
                lastRound.setForeground(Theme.muted());
            });
        }
        render();
    }

    @Override
    public void onMessageReceive(long id, String message) {
        if (id != Constants.GAME_EVENT_CHANNEL || message == null) {
            return;
        }
        Matcher m = ROUND.matcher(message);
        if (m.find()) {
            Theme.onUi(() -> roundLabel.setText("Round " + m.group(1)));
            render();
        }
    }

    /** Big square button showing a move's emoji and name. */
    private static final class MoveButton extends JButton {
        private final Move move;
        private boolean chosen;

        MoveButton(Move move) {
            this.move = move;
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(98, 116));
            setFocusPainted(false);
            JLabel icon = new JLabel(" ", SwingConstants.CENTER);
            Font emoji = Theme.emojiFont(move.symbol(), 40f);
            if (emoji != null) {
                icon.setText(move.symbol());
                icon.setFont(emoji);
            }
            JLabel name = new JLabel(move.label(), SwingConstants.CENTER);
            name.setFont(name.getFont().deriveFont(Font.BOLD, 14f));
            icon.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
            name.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
            add(icon, BorderLayout.CENTER);
            add(name, BorderLayout.SOUTH);
            applyStyle();
        }

        void setChosen(boolean chosen) {
            if (this.chosen != chosen) {
                this.chosen = chosen;
                applyStyle();
            }
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            for (java.awt.Component c : getComponents()) {
                c.setEnabled(enabled || chosen);
            }
        }

        private void applyStyle() {
            putClientProperty("FlatLaf.style", chosen
                    ? "arc: 22; background: #8B5CF6; foreground: #FFFFFF; borderColor: #A78BFA; borderWidth: 2"
                    : "arc: 22; borderWidth: 1");
            for (java.awt.Component c : getComponents()) {
                c.setForeground(chosen ? Color.WHITE : null);
            }
            getAccessibleContext().setAccessibleName(move.label());
        }
    }
}
