package Project.Client;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import Project.Client.Interfaces.ICardControls;
import Project.Client.Interfaces.IConnectionEvents;
import Project.Client.Interfaces.IRoomEvents;
import Project.Client.Views.ChatGameView;
import Project.Client.Views.ConnectionView;
import Project.Client.Views.HeaderBar;
import Project.Client.Views.MenuBar;
import Project.Client.Views.RoomsView;
import Project.Common.LoggerUtil;

/**
 * Main window. Shows the sign-in screen until connected, then the lobby / game screen.
 */
public class ClientUI extends JFrame implements ICardControls, IConnectionEvents, IRoomEvents {
    public static final String APP_NAME = "RPS Arena";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);
    private final HeaderBar header;
    private final ConnectionView connectionView;
    private final ChatGameView chatGameView;

    {
        // statically initialize the client-side LoggerUtil
        LoggerUtil.LoggerConfig config = new LoggerUtil.LoggerConfig();
        config.setFileSizeLimit(2048 * 1024); // 2MB
        config.setFileCount(1);
        config.setLogLocation("client-ui.log");
        LoggerUtil.INSTANCE.setConfig(config);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Theme.install();
                new ClientUI(APP_NAME);
            } catch (Throwable t) {
                LoggerUtil.INSTANCE.severe("Unhandled exception in main thread", t);
            }
        });
    }

    public ClientUI(String title) {
        super(title);
        setMinimumSize(new Dimension(1000, 660));
        setSize(new Dimension(1240, 800));
        setLocationRelativeTo(null);
        Client.INSTANCE.registerCallback(this);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent windowEvent) {
                confirmQuit();
            }
        });

        setJMenuBar(new MenuBar(this, this));

        Container frameContainer = getContentPane();
        header = new HeaderBar();
        header.setVisible(false);
        frameContainer.add(header, BorderLayout.NORTH);
        frameContainer.add(cardContainer, BorderLayout.CENTER);

        // Views register themselves with the card layout via registerView().
        connectionView = new ConnectionView(this);
        chatGameView = new ChatGameView(this);
        new RoomsView(this);

        showView(CardViewName.CONNECT);
        setVisible(true);
    }

    /** Asks before closing while connected, then disconnects cleanly. */
    public void confirmQuit() {
        if (!Client.INSTANCE.isMyClientIdSet()) {
            System.exit(0);
        }
        int response = JOptionPane.showConfirmDialog(this, "Leave the game and close RPS Arena?", "Quit",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (response == JOptionPane.YES_OPTION) {
            try {
                Client.INSTANCE.sendDisconnect();
            } catch (NullPointerException | IOException e) {
                LoggerUtil.INSTANCE.severe("Error during disconnect: " + e.getMessage());
            }
            System.exit(0);
        }
    }

    /** Redirects to the sign-in screen if the visible view needs a connection that doesn't exist. */
    private void enforceConnection() {
        Component visible = List.of(cardContainer.getComponents()).stream().filter(Component::isVisible)
                .findFirst().orElse(null);
        if (visible == null || visible.getName() == null) {
            return;
        }
        CardViewName view = Enum.valueOf(CardViewName.class, visible.getName());
        if (!Client.INSTANCE.isMyClientIdSet() && CardViewName.viewRequiresConnection(view)) {
            cardLayout.show(cardContainer, CardViewName.CONNECT.name());
        }
    }

    // UI interface callbacks start
    @Override
    public void nextView() {
        cardLayout.next(cardContainer);
        enforceConnection();
    }

    @Override
    public void previousView() {
        showView(Client.INSTANCE.isMyClientIdSet() ? CardViewName.CHAT_GAME_SCREEN : CardViewName.CONNECT);
    }

    @Override
    public void showView(String viewName) {
        cardLayout.show(cardContainer, viewName);
        enforceConnection();
    }

    @Override
    public void showView(CardViewName viewEnum) {
        showView(viewEnum.name());
    }

    @Override
    public void registerView(String viewName, JPanel panelView) {
        cardContainer.add(panelView, viewName);
    }

    @Override
    public void connect() {
        String username = connectionView.getUsername();
        String host = connectionView.getHost();
        int port = connectionView.getPort();
        setTitle(String.format("%s - %s", APP_NAME, username));
        // Connecting blocks, so keep it off the Swing thread.
        new Thread(() -> {
            boolean ok = Client.INSTANCE.connect(host, port, username);
            if (!ok) {
                SwingUtilities.invokeLater(() -> {
                    setTitle(APP_NAME);
                    connectionView.showError(String.format("Couldn't reach a server at %s:%d. Is it running?",
                            host, port));
                });
            }
        }, "connect").start();
    }
    // UI interface callbacks end

    // Client interface callbacks start
    @Override
    public void onClientDisconnect(long clientId) {
        if (Client.INSTANCE.isMyClientId(clientId)) {
            SwingUtilities.invokeLater(() -> {
                header.setVisible(false);
                setTitle(APP_NAME);
                showView(CardViewName.CONNECT);
                connectionView.showError("You were disconnected from the server.");
            });
        }
    }

    @Override
    public void onReceiveClientId(long clientId) {
        SwingUtilities.invokeLater(() -> {
            header.setVisible(true);
            showView(CardViewName.CHAT_GAME_SCREEN);
            chatGameView.showChatOnlyView();
        });
    }

    @Override
    public void onRoomAction(long clientId, String roomName, boolean isJoin, boolean isQuiet) {
        // HeaderBar and ChatGameView track room changes themselves.
    }

    @Override
    public void onReceiveRoomList(List<String> rooms, String message) {
        // handled by the lobby and rooms views
    }
    // Client interface callbacks end
}
