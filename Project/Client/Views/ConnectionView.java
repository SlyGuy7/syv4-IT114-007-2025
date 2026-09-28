package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import Project.Client.CardViewName;
import Project.Client.Interfaces.ICardControls;
import Project.Client.Theme;
import Project.Common.Move;

/** Sign-in screen: player name, server host and port. */
public class ConnectionView extends JPanel {
    private final JTextField nameField = new JTextField(18);
    private final JTextField hostField = new JTextField("127.0.0.1", 18);
    private final JTextField portField = new JTextField("3000", 6);
    private final JLabel error = new JLabel(" ");
    private final JButton connectButton = Theme.primaryButton("Join the arena");
    private String username;
    private String host;
    private int port;

    public ConnectionView(ICardControls controls) {
        super(new GridBagLayout());
        setName(CardViewName.CONNECT.name());
        controls.registerView(CardViewName.CONNECT.name(), this);

        JPanel card = new Card(new BorderLayout(0, 18), 32);

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        String hands = Move.ROCK.symbol() + " " + Move.PAPER.symbol() + " " + Move.SCISSORS.symbol();
        JLabel icons = new JLabel(hands);
        java.awt.Font emoji = Theme.emojiFont(hands, 34f);
        if (emoji != null) {
            icons.setFont(emoji);
        } else {
            icons.setText(" ");
        }
        icons.setForeground(Theme.ACCENT);
        JLabel title = Theme.title("RPS Arena", 30f);
        JLabel subtitle = Theme.mutedLabel("Multiplayer Rock, Paper, Scissors. Last player standing wins.");
        for (JLabel l : new JLabel[] { icons, title, subtitle }) {
            l.setAlignmentX(LEFT_ALIGNMENT);
            heading.add(l);
        }
        heading.add(javax.swing.Box.createVerticalStrut(2));
        card.add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 4, 0);

        Theme.placeholder(nameField, "e.g. Steven");
        Theme.placeholder(hostField, "127.0.0.1");
        addField(form, c, "Your name", nameField);

        JPanel server = new JPanel(new GridBagLayout());
        server.setOpaque(false);
        GridBagConstraints s = new GridBagConstraints();
        s.fill = GridBagConstraints.HORIZONTAL;
        s.gridy = 0;
        s.weightx = 1;
        server.add(labelled("Server", hostField), s);
        s.weightx = 0;
        s.insets = new Insets(0, 10, 0, 0);
        server.add(labelled("Port", portField), s);
        c.insets = new Insets(10, 0, 0, 0);
        form.add(server, c);

        error.setForeground(Theme.DANGER);
        c.insets = new Insets(10, 0, 0, 0);
        form.add(error, c);
        card.add(form, BorderLayout.CENTER);

        connectButton.addActionListener(_ -> onConnect(controls));
        nameField.addActionListener(_ -> onConnect(controls));
        hostField.addActionListener(_ -> onConnect(controls));
        portField.addActionListener(_ -> onConnect(controls));
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(connectButton, BorderLayout.CENTER);
        JLabel hint = Theme.mutedLabel("Start a server first:  ./gradlew server");
        hint.setHorizontalAlignment(SwingConstants.CENTER);
        hint.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        actions.add(hint, BorderLayout.SOUTH);
        card.add(actions, BorderLayout.SOUTH);

        Theme.fixedWidth(card, 440);
        add(card);
    }

    private static JPanel labelled(String label, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(Theme.sectionLabel(label), BorderLayout.NORTH);
        field.putClientProperty("FlatLaf.style", "margin: 6,8,6,8");
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static void addField(JPanel form, GridBagConstraints c, String label, JTextField field) {
        form.add(labelled(label, field), c);
    }

    private void onConnect(ICardControls controls) {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showError("Enter a name so other players know who you are.");
            nameField.requestFocusInWindow();
            return;
        }
        if (!name.matches("[A-Za-z0-9_\\- ]{1,20}")) {
            showError("Names can be up to 20 letters, numbers, spaces, - or _.");
            return;
        }
        int parsedPort;
        try {
            parsedPort = Integer.parseInt(portField.getText().trim());
            if (parsedPort < 1 || parsedPort > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showError("Port must be a number from 1 to 65535.");
            return;
        }
        username = name;
        host = hostField.getText().trim().isEmpty() ? "127.0.0.1" : hostField.getText().trim();
        port = parsedPort;
        error.setText("Connecting...");
        error.setForeground(Theme.muted());
        controls.connect();
    }

    /** Shows a problem under the form (e.g. the server couldn't be reached). */
    public void showError(String message) {
        error.setForeground(Theme.DANGER);
        error.setText(message);
    }

    public String getUsername() {
        return username;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }
}
