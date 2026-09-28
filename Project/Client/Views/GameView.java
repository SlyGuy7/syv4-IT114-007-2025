package Project.Client.Views;

import java.awt.BorderLayout;
import java.awt.CardLayout;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import Project.Client.Client;
import Project.Client.Theme;
import Project.Client.Interfaces.IPhaseEvent;
import Project.Common.Phase;

/** The middle of the game screen: ready-up or play area on top, the game log underneath. */
public class GameView extends JPanel implements IPhaseEvent {
    private static final String READY_PANEL = "READY";
    private static final String PLAY_PANEL = "PLAY";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel stage = new JPanel(cardLayout);
    private final PlayView playView = new PlayView();

    public GameView() {
        super(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        stage.setOpaque(false);
        stage.add(new ReadyView(), READY_PANEL);
        stage.add(playView, PLAY_PANEL);
        add(stage, BorderLayout.CENTER);

        GameEventsView events = new GameEventsView();
        events.setPreferredSize(new java.awt.Dimension(10, 190));
        add(events, BorderLayout.SOUTH);

        Client.INSTANCE.registerCallback(this);
    }

    @Override
    public void onReceivePhase(Phase phase) {
        Theme.onUi(() -> cardLayout.show(stage, phase == Phase.IN_PROGRESS ? PLAY_PANEL : READY_PANEL));
    }
}
