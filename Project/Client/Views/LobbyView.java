package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.RoomAction;

/** What you see in the lobby: create a game room or join an existing one. */
public class LobbyView extends JPanel implements IRoomEvents {
    private final JPanel roomList = new JPanel();
    private final JLabel status = Theme.mutedLabel(" ");
    private final JTextField newRoom = new JTextField();

    public LobbyView() {
        super(new BorderLayout(0, 18));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Find a game", 24f);
        JLabel subtitle = Theme.mutedLabel("Start your own room and invite friends, or jump into one that's open.");
        title.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        add(heading, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 18, 0));
        columns.setOpaque(false);
        columns.add(createCard());
        columns.add(joinCard());
        add(columns, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });
        Client.INSTANCE.registerCallback(this);
    }

    private JPanel createCard() {
        Card card = new Card(new BorderLayout(0, 14), 22);
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Start a room", 17f);
        JLabel text = Theme.mutedLabel("<html>You'll be the host: you choose when RPS-5 mode is on.</html>");
        title.setAlignmentX(LEFT_ALIGNMENT);
        text.setAlignmentX(LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(text);
        card.add(top, BorderLayout.NORTH);

        JPanel form = new JPanel(new BorderLayout(10, 0));
        form.setOpaque(false);
        Theme.placeholder(newRoom, "Room name, e.g. friday-night");
        newRoom.putClientProperty("FlatLaf.style", "margin: 6,8,6,8");
        JButton create = Theme.primaryButton("Create");
        create.addActionListener(_ -> createRoom());
        newRoom.addActionListener(_ -> createRoom());
        form.add(newRoom, BorderLayout.CENTER);
        form.add(create, BorderLayout.EAST);
        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setOpaque(false);
        formWrap.add(form, BorderLayout.NORTH);
        card.add(formWrap, BorderLayout.CENTER);
        return card;
    }

    private JPanel joinCard() {
        Card card = new Card(new BorderLayout(0, 10), 22);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.title("Open rooms", 17f), BorderLayout.WEST);
        JButton refresh = Theme.subtleButton("Refresh");
        refresh.addActionListener(_ -> refresh());
        top.add(refresh, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        roomList.setOpaque(false);
        roomList.setLayout(new GridBagLayout());
        JScrollPane scroll = new JScrollPane(roomList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        card.add(status, BorderLayout.SOUTH);
        return card;
    }

    private void createRoom() {
        String name = newRoom.getText().trim();
        if (name.isEmpty()) {
            status.setText("Give your room a name first.");
            newRoom.requestFocusInWindow();
            return;
        }
        if (!name.matches("[A-Za-z0-9_\\-]{2,24}")) {
            status.setText("Room names: 2-24 letters, numbers, - or _ (no spaces).");
            return;
        }
        try {
            Client.INSTANCE.sendRoomAction(name, RoomAction.CREATE);
            newRoom.setText("");
        } catch (IOException e) {
            status.setText("Couldn't create the room: " + e.getMessage());
        }
    }

    private void join(String room) {
        try {
            Client.INSTANCE.sendRoomAction(room, RoomAction.JOIN);
        } catch (IOException e) {
            status.setText("Couldn't join: " + e.getMessage());
        }
    }

    /** Asks the server for every room (an empty search matches all of them). */
    public void refresh() {
        if (!Client.INSTANCE.isMyClientIdSet()) {
            return;
        }
        try {
            Client.INSTANCE.sendRoomAction("", RoomAction.LIST);
        } catch (IOException e) {
            LoggerUtil.INSTANCE.warning("Couldn't list rooms: " + e.getMessage());
        }
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        List<String> games = rooms == null ? List.of()
                : rooms.stream().filter(r -> !Constants.LOBBY.equalsIgnoreCase(r)).toList();
        Theme.onUi(() -> {
            roomList.removeAll();
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(0, 0, 8, 0);
            for (String room : games) {
                roomList.add(roomRow(room), c);
            }
            c.weighty = 1;
            roomList.add(Box.createGlue(), c);
            status.setText(games.isEmpty() ? "No rooms yet. Start one!"
                    : games.size() + (games.size() == 1 ? " room open" : " rooms open"));
            roomList.revalidate();
            roomList.repaint();
        });
    }

    private JPanel roomRow(String room) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.putClientProperty("FlatLaf.style", "arc: 12");
        row.setBackground(Theme.blend(Theme.surface(), Theme.isDark() ? java.awt.Color.WHITE : java.awt.Color.BLACK, 0.04f));
        row.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 8));
        JLabel name = new JLabel(room);
        name.setFont(name.getFont().deriveFont(java.awt.Font.BOLD));
        row.add(name, BorderLayout.CENTER);
        JButton join = new JButton("Join");
        join.addActionListener(_ -> join(room));
        row.add(join, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return row;
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (Client.INSTANCE.isMyClientId(clientId) && isJoin && Constants.LOBBY.equalsIgnoreCase(roomName)) {
            refresh();
        }
    }
}
