package Project.Client.Views;

import java.awt.event.KeyEvent;
import java.io.IOException;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import Project.Client.CardViewName;
import Project.Client.Client;
import Project.Client.ClientUI;
import Project.Client.Theme;
import Project.Client.Interfaces.ICardControls;
import Project.Common.Constants;
import Project.Common.LoggerUtil;
import Project.Common.RoomAction;

public class MenuBar extends JMenuBar {
    public MenuBar(ICardControls controls, JFrame frame) {
        JMenu game = new JMenu("Game");
        JMenuItem rooms = new JMenuItem("Browse rooms...");
        rooms.addActionListener(_ -> controls.showView(CardViewName.ROOMS.name()));
        game.add(rooms);
        JMenuItem leave = new JMenuItem("Back to lobby");
        leave.addActionListener(_ -> {
            try {
                Client.INSTANCE.sendRoomAction(Constants.LOBBY, RoomAction.LEAVE);
            } catch (IOException | NullPointerException e) {
                LoggerUtil.INSTANCE.warning("Couldn't leave room: " + e.getMessage());
            }
        });
        game.add(leave);
        game.addSeparator();
        JMenuItem quit = new JMenuItem("Quit");
        quit.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        quit.addActionListener(_ -> {
            if (frame instanceof ClientUI ui) {
                ui.confirmQuit();
            } else {
                System.exit(0);
            }
        });
        game.add(quit);
        add(game);

        JMenu view = new JMenu("View");
        JCheckBoxMenuItem darkMode = new JCheckBoxMenuItem("Dark mode", Theme.isDark());
        darkMode.addActionListener(_ -> {
            Theme.toggleDarkMode();
            SwingUtilities.updateComponentTreeUI(frame);
            darkMode.setSelected(Theme.isDark());
        });
        view.add(darkMode);
        add(view);

        JMenu help = new JMenu("Help");
        JMenuItem rules = new JMenuItem("How to play");
        rules.addActionListener(_ -> JOptionPane.showMessageDialog(frame, Rules.HTML, "How to play",
                JOptionPane.INFORMATION_MESSAGE));
        help.add(rules);
        add(help);
    }
}
