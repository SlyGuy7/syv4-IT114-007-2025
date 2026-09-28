package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IGameStateEvents;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Client.Interfaces.IRoomEvents;
import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.Move;
import Project.Common.Phase;
import Project.Common.RoomAction;

/** Top bar: app name, current room and phase, the player's name and a Leave button. */
public class HeaderBar extends JPanel implements IRoomEvents, IPhaseEvent, IGameStateEvents {
    private final JLabel room = new JLabel();
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JLabel me = new JLabel();
    private final JButton leave = new JButton("Leave room");
    private Phase phase = null;

    public HeaderBar() {
        super(new BorderLayout());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
                BorderFactory.createEmptyBorder(10, 18, 10, 14)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel logo = new JLabel(Move.ROCK.symbol());
        Font emoji = Theme.emojiFont(Move.ROCK.symbol(), 20f);
        if (emoji != null) {
            logo.setFont(emoji);
            logo.setForeground(Theme.ACCENT);
            left.add(logo);
        }
        left.add(Theme.title("RPS Arena", 16f));
        JLabel divider = Theme.mutedLabel("/");
        left.add(divider);
        room.setFont(room.getFont().deriveFont(Font.BOLD));
        left.add(room);
        add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        chips.setOpaque(false);
        right.add(chips);
        right.add(me);
        leave.putClientProperty("JButton.buttonType", "roundRect");
        leave.addActionListener(_ -> {
            try {
                Client.INSTANCE.sendRoomAction(Constants.LOBBY, RoomAction.LEAVE);
            } catch (IOException e) {
                LoggerUtil.INSTANCE.warning("Couldn't leave room: " + e.getMessage());
            }
        });
        right.add(leave);
        add(right, BorderLayout.EAST);

        Client.INSTANCE.registerCallback(this);
        render();
    }

    private void render() {
        Theme.onUi(() -> {
            String current = Client.INSTANCE.getCurrentRoom();
            boolean inLobby = current == null || Constants.LOBBY.equalsIgnoreCase(current);
            room.setText(inLobby ? "Lobby" : current);
            leave.setVisible(!inLobby);

            chips.removeAll();
            if (!inLobby && phase != null) {
                chips.add(phase == Phase.IN_PROGRESS ? Theme.chip("GAME IN PROGRESS", Theme.SUCCESS)
                        : Theme.chip("WAITING FOR PLAYERS", Theme.WARNING));
                if (Client.INSTANCE.isRps5Enabled()) {
                    chips.add(Theme.chip("RPS-5", Theme.ACCENT));
                }
                if (Client.INSTANCE.isHost()) {
                    chips.add(Theme.chip("HOST", Theme.INFO));
                }
            }
            if (Client.INSTANCE.isMyClientIdSet()) {
                me.setText(Client.INSTANCE.getDisplayNameFromId(Client.INSTANCE.getMyClientId()));
            }
            revalidate();
            repaint();
        });
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        if (Client.INSTANCE.isMyClientId(clientId) && isJoin) {
            phase = null;
        }
        render();
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
    }

    @Override
    public void onReceivePhase(Phase phase) {
        this.phase = phase;
        render();
    }

    @Override
    public void onSettings(boolean rps5Enabled, long hostId) {
        render();
    }
}
