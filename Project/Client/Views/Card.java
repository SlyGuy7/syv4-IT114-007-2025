package Project.Client.Views;

import java.awt.LayoutManager;

import javax.swing.JPanel;

import Project.Client.Theme;

/** Rounded, slightly raised panel that follows the current light/dark theme. */
public class Card extends JPanel {
    private final int padding;

    public Card(LayoutManager layout, int padding) {
        super(layout);
        this.padding = padding;
        applyStyle();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        applyStyle();
    }

    private void applyStyle() {
        putClientProperty("FlatLaf.style", "arc: 18");
        setBackground(Theme.surface());
        // padding is 0 while the superclass constructor calls updateUI()
        setBorder(Theme.padding(padding));
    }
}
