package Project.Client.Views;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Comparator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IGameStateEvents;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Client.Interfaces.IPointsEvent;
import Project.Client.Interfaces.IReadyEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Client.Interfaces.ITurnEvent;
import Project.Common.Phase;
import Project.Common.User;

/** Scoreboard: everyone in the room with their status and points, leaders first. */
public class PlayerListView extends JPanel
        implements IRoomEvents, IReadyEvent, IPointsEvent, ITurnEvent, IGameStateEvents, IPhaseEvent {
    private static final Color[] AVATAR_COLORS = { new Color(0x8B5CF6), new Color(0x06B6D4), new Color(0xF97316),
            new Color(0x22C55E), new Color(0xEC4899), new Color(0xEAB308), new Color(0x3B82F6), new Color(0x14B8A6) };

    private final DefaultListModel<User> model = new DefaultListModel<>();
    private final JLabel count = Theme.mutedLabel("");
    private Phase phase = Phase.READY;

    public PlayerListView() {
        super(new BorderLayout());
        Card card = new Card(new BorderLayout(0, 10), 14);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.sectionLabel("Players"), BorderLayout.WEST);
        top.add(count, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        JList<User> list = new JList<>(model);
        list.setCellRenderer(new Row());
        list.setOpaque(false);
        list.setFocusable(false);
        list.setSelectionModel(new javax.swing.DefaultListSelectionModel() {
            @Override
            public void setSelectionInterval(int a, int b) {
                // read-only list
            }
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        Client.INSTANCE.registerCallback(this);
    }

    /** Stable colour per player, shared with the chat. */
    public static Color colorFor(long clientId) {
        return AVATAR_COLORS[(int) Math.floorMod(clientId, (long) AVATAR_COLORS.length)];
    }

    private void refresh() {
        List<User> users = Client.INSTANCE.getKnownClients().values().stream()
                .sorted(Comparator.comparing(this::isOut)
                        .thenComparing(Comparator.comparingInt(User::getPoints).reversed())
                        .thenComparing(u -> String.valueOf(u.getClientName()), String.CASE_INSENSITIVE_ORDER))
                .toList();
        Theme.onUi(() -> {
            model.clear();
            users.forEach(model::addElement);
            count.setText(String.valueOf(users.size()));
        });
    }

    /** Knocked out of the game in progress (between games everyone is shown as a player again). */
    private boolean isOut(User user) {
        return phase == Phase.IN_PROGRESS && user.isEliminated();
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        refresh();
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
    }

    @Override
    public void onReceiveReady(long clientId, boolean isReady, boolean isQuiet) {
        refresh();
    }

    @Override
    public void onPointsUpdate(long clientId, int points) {
        refresh();
    }

    @Override
    public void onTookTurn(long clientId, boolean didTakeTurn) {
        refresh();
    }

    @Override
    public void onEliminated(long clientId, boolean eliminated) {
        refresh();
    }

    @Override
    public void onReceivePhase(Phase phase) {
        this.phase = phase;
        refresh();
    }

    /** One scoreboard row: avatar, name, status chip, points. */
    private final class Row extends JPanel implements ListCellRenderer<User> {
        private final Avatar avatar = new Avatar();
        private final JLabel name = new JLabel();
        private final JPanel statusHolder = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        private final JLabel points = new JLabel();

        Row() {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(7, 2, 7, 4));
            add(avatar, BorderLayout.WEST);
            JPanel middle = new JPanel();
            middle.setOpaque(false);
            middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
            name.setFont(name.getFont().deriveFont(Font.BOLD));
            statusHolder.setOpaque(false);
            name.setAlignmentX(LEFT_ALIGNMENT);
            statusHolder.setAlignmentX(LEFT_ALIGNMENT);
            middle.add(name);
            middle.add(javax.swing.Box.createVerticalStrut(3));
            middle.add(statusHolder);
            add(middle, BorderLayout.CENTER);
            points.setFont(points.getFont().deriveFont(Font.BOLD, 18f));
            add(points, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends User> list, User user, int index,
                boolean selected, boolean focused) {
            boolean me = Client.INSTANCE.isMyClientId(user.getClientId());
            avatar.set(user.getClientName(), colorFor(user.getClientId()), isOut(user));
            name.setText(user.getClientName() + (me ? "  (you)" : ""));
            name.setForeground(isOut(user) ? Theme.muted() : list.getForeground());

            statusHolder.removeAll();
            statusHolder.add(statusChip(user));

            int pts = Math.max(0, user.getPoints());
            points.setText(String.valueOf(pts));
            points.setForeground(isOut(user) ? Theme.muted() : list.getForeground());
            points.setToolTipText(pts + (pts == 1 ? " point" : " points"));
            return this;
        }

        private JLabel statusChip(User user) {
            if (isOut(user)) {
                return Theme.chip("OUT", Theme.DANGER);
            }
            if (phase == Phase.IN_PROGRESS) {
                if (!user.isReady()) {
                    return Theme.chip("WATCHING", Theme.muted());
                }
                return user.didTakeTurn() ? Theme.chip("LOCKED IN", Theme.SUCCESS) : Theme.chip("THINKING", Theme.WARNING);
            }
            return user.isReady() ? Theme.chip("READY", Theme.SUCCESS) : Theme.chip("NOT READY", Theme.muted());
        }
    }

    /** Circle with the player's initial. */
    private static final class Avatar extends JComponent {
        private String initial = "?";
        private Color color = Color.GRAY;
        private boolean faded;

        Avatar() {
            setPreferredSize(new Dimension(34, 34));
        }

        void set(String name, Color color, boolean faded) {
            this.initial = name == null || name.isBlank() ? "?" : name.substring(0, 1).toUpperCase();
            this.color = color;
            this.faded = faded;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 2;
            int y = (getHeight() - size) / 2;
            Color fill = faded ? Theme.withAlpha(color, 70) : color;
            g2.setColor(fill);
            g2.fillOval(1, y, size, size);
            if (faded) {
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(Theme.withAlpha(Theme.DANGER, 200));
                g2.drawLine(size / 4, y + size / 4, size * 3 / 4 + 1, y + size * 3 / 4);
            }
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
            FontMetrics fm = g2.getFontMetrics();
            int tx = 1 + (size - fm.stringWidth(initial)) / 2;
            int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initial, tx, ty);
            g2.dispose();
        }
    }
}
